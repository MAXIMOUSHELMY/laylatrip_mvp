package LaylaTrip.booking.checkout;

import LaylaTrip.provider.ProviderMoney;
import LaylaTrip.payment.workflow.PaymentWorkflow;
import LaylaTrip.finance.BookingFinance;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.time.Period;
import java.util.*;

import static LaylaTrip.booking.checkout.SandboxBookingProvider.Kind;

@Service
public final class UnifiedBookingService {
    private final CheckoutStore store;
    private final TransactionTemplate tx;
    private final SandboxBookingProvider provider;
    private final PaymentWorkflow payments;
    private final BookingFinance finance;
    private final LaylaTrip.notification.BusinessNotifications notifications;
    private final TravelerSnapshot encryption;
    private final ObjectMapper json;

    UnifiedBookingService(CheckoutStore store, TransactionTemplate tx, SandboxBookingProvider provider,
            PaymentWorkflow payments, BookingFinance finance, TravelerSnapshot encryption, ObjectMapper json,
            LaylaTrip.notification.BusinessNotifications notifications) {
        this.store = store;
        this.tx = tx;
        this.provider = provider;
        this.payments = payments;
        this.finance = finance;
        this.notifications = notifications;
        this.encryption = encryption;
        this.json = json;
    }

    private record Claim(long id, Map<String, Object> payload) {}
    private record Preparation(BigDecimal amount, String currency, Instant deadline, JsonNode passengers, JsonNode terms, JsonNode slices) {}

    BookingResponse book(long user, Kind kind, String key, BookingRequest request) {
        return book(user,kind,key,request,null);
    }

    BookingResponse book(long user, Kind kind, String key, BookingRequest request, BookReview approved) {
        if (key == null || !key.matches("[A-Za-z0-9_-]{8,80}")) {
            throw error(HttpStatus.BAD_REQUEST, "Invalid idempotency key");
        }
        byte[] fingerprint = fingerprint(kind, request);
        var replay = store.replay(user, key);
        if (replay != null) return detail(user, match(replay, fingerprint));
        validateReferences(kind, request);
        var offer = ownedOffer(user, kind, request);
        provider.requireSandbox(kind);
        Preparation price = prepare(kind, offer);
        var financialQuote = finance.quote(kind.name(), price.amount(), price.currency());
        if (approved != null && !review(user,kind,request,offer,price,financialQuote).equals(approved))
            throw error(HttpStatus.CONFLICT,"Itinerary, price or terms changed; review again");
        if (!price.currency().equals(request.approvedCurrency()) ||
                financialQuote.sellingPrice().compareTo(request.approvedAmount()) != 0) {
            throw error(HttpStatus.CONFLICT, "Supplier price differs from the approved amount");
        }
        Claim claim = tx.execute(status -> reserve(user, kind, key, fingerprint, request, offer, price, financialQuote));
        if (claim.payload() == null) return detail(user, claim.id());

        String reference;
        try {
            reference = provider.create(kind, claim.payload());
        } catch (SandboxBookingProvider.Rejected rejected) {
            finishBooking(claim.id(), kind, "SUBMITTING", "REJECTED", null, null);
            return detail(user, claim.id());
        } catch (RuntimeException failure) {
            finishBooking(claim.id(), kind, "SUBMITTING", "UNKNOWN", null, null);
            return detail(user, claim.id());
        }
        tx.executeWithoutResult(status -> store.recordBookingReference(claim.id(), reference));
        verifyBooking(detail(user, claim.id()), kind, reference);
        return detail(user, claim.id());
    }

    public record BookReview(JsonNode itinerary, BigDecimal amount, String currency, JsonNode terms,
                             String termsSource, List<Long> travelers) {}

    BookReview review(long user, Kind kind, BookingRequest request) {
        validateReferences(kind,request);
        var offer=ownedOffer(user,kind,request);
        var price=prepare(kind,offer);
        return review(user,kind,request,offer,price,finance.quote(kind.name(),price.amount(),price.currency()));
    }

    private BookReview review(long user,Kind kind,BookingRequest request,CheckoutStore.Offer offer,Preparation price,BookingFinance.Quote quote) {
        JsonNode terms=price.terms();
        if (kind==Kind.FLIGHT) checkReviewItinerary(offer.itinerary(),price.slices());
        if (kind==Kind.HOTEL) {
            String raw=store.jdbc().queryForObject("SELECT supplier_terms::text FROM hotel_prebook_sessions WHERE id=?",
                    String.class,request.prebookSessionId());
            terms=raw==null?null:json.readTree(raw);
        }
        var travelers=request.travelers().stream().map(BookingRequest.Guest::travelerId).toList();
        if (travelers.stream().distinct().count()!=travelers.size() || travelers.stream().anyMatch(id->
                !Boolean.TRUE.equals(store.jdbc().queryForObject(
                        "SELECT EXISTS(SELECT 1 FROM travelers WHERE id=? AND user_id=?)",Boolean.class,id,user))))
            throw error(HttpStatus.BAD_REQUEST,"Invalid or unavailable traveler");
        if (terms==null||terms.isNull()||terms.isMissingNode()||terms.isEmpty()
                || (kind==Kind.FLIGHT&&!terms.path("refund_before_departure").path("allowed").isBoolean())
                || (terms.isTextual()&&terms.asText().isBlank()) || terms.toString().length()>12000)
            throw error(HttpStatus.CONFLICT,"Cancellation terms unavailable for chat booking");
        return new BookReview(offer.itinerary(),quote.sellingPrice().stripTrailingZeros(),quote.currency(),terms,
                kind==Kind.FLIGHT?"DUFFEL_REVALIDATED_OFFER":"LITEAPI_PREBOOK",travelers);
    }

    private static void checkReviewItinerary(JsonNode itinerary,JsonNode slices) {
        int index=0,sliceNumber=0;
        JsonNode saved=itinerary.path("segments");
        if (!slices.isArray()||slices.isEmpty()||!saved.isArray()||saved.isEmpty())
            throw error(HttpStatus.CONFLICT,"Supplier itinerary unavailable for chat review");
        for(var slice:slices) {
            sliceNumber++;
            for(var current:slice.path("segments")) {
                var segment=saved.path(index++);
                String flightNumber=current.path("marketing_carrier").path("iata_code").asText("")
                        +current.path("marketing_carrier_flight_number").asText("");
                if (segment.path("slice").asInt()!=sliceNumber
                        || !segment.path("origin").asText().equals(current.path("origin").path("iata_code").asText())
                        || !segment.path("destination").asText().equals(current.path("destination").path("iata_code").asText())
                        || !segment.path("flightNumber").asText().equals(flightNumber)
                        || !sameDateTime(segment.path("departureAt").asText(),current.path("departing_at").asText())
                        || !sameDateTime(segment.path("arrivalAt").asText(),current.path("arriving_at").asText()))
                    throw error(HttpStatus.CONFLICT,"Supplier itinerary changed; search again");
            }
        }
        if (index!=saved.size()) throw error(HttpStatus.CONFLICT,"Supplier itinerary changed; search again");
    }

    private static boolean sameDateTime(String stored,String remote) {
        try {
            return java.time.LocalDateTime.parse(stored).equals(java.time.LocalDateTime.parse(remote));
        } catch (java.time.format.DateTimeParseException ex) { return false; }
    }

    record PriceApproval(BigDecimal amount, String currency) {}

    PriceApproval quote(long user, Kind kind, String reference, UUID session) {
        var identity = new BookingRequest(reference, session, null, null, List.of());
        validateReferences(kind, identity);
        var offer = ownedOffer(user, kind, identity);
        var price = prepare(kind, offer);
        var quote = finance.quote(kind.name(), price.amount(), price.currency());
        return new PriceApproval(quote.sellingPrice(), quote.currency());
    }

    private CheckoutStore.Offer ownedOffer(long user, Kind kind, BookingRequest request) {
        var offer = kind == Kind.FLIGHT ? store.flight(user, request.offerReference())
                : store.hotel(user, request.prebookSessionId());
        if (offer == null) throw error(HttpStatus.NOT_FOUND, "Offer not found");
        checkExpiry(offer.expiresAt());
        return offer;
    }

    private Preparation prepare(Kind kind, CheckoutStore.Offer offer) {
        if (kind == Kind.HOTEL) {
            if (!ProviderMoney.fitsOfferStorage(offer.amount(), offer.currency()) || offer.amount().signum() <= 0) {
                throw error(HttpStatus.CONFLICT, "Unsupported hotel rate");
            }
            return new Preparation(offer.amount(), offer.currency(), offer.expiresAt(), null, null, null);
        }
        JsonNode current = provider.flightOffer(offer.reference());
        if (!current.path("passenger_identity_documents_required").isBoolean()
                || current.path("passenger_identity_documents_required").booleanValue()) {
            throw error(HttpStatus.CONFLICT, "Offer requires identity-document handling");
        }
        BigDecimal amount;
        Instant deadline;
        String currency = current.path("total_currency").asText();
        try {
            amount = new BigDecimal(current.path("total_amount").asText());
            deadline = Instant.parse(current.path("expires_at").asText());
        } catch (RuntimeException failure) {
            throw error(HttpStatus.BAD_GATEWAY, "Invalid supplier price or expiry");
        }
        if (!ProviderMoney.fitsOfferStorage(amount, currency) || amount.signum() <= 0) {
            throw error(HttpStatus.BAD_GATEWAY, "Unsupported flight rate");
        }
        checkExpiry(deadline);
        return new Preparation(amount, currency, deadline, current.path("passengers"), current.path("conditions"),current.path("slices"));
    }

    private Claim reserve(long user, Kind kind, String key, byte[] fingerprint, BookingRequest request,
            CheckoutStore.Offer original, Preparation price, BookingFinance.Quote financialQuote) {
        var replay = store.replay(user, key);
        if (replay != null) return new Claim(match(replay, fingerprint), null);
        var offer = ownedOffer(user, kind, request);
        if (offer.id() != original.id() || !offer.itinerary().equals(original.itinerary())) {
            throw error(HttpStatus.CONFLICT, "Offer changed during checkout");
        }
        checkExpiry(price.deadline());
        var travelers = request.travelers().stream().map(guest -> store.traveler(user, guest.travelerId())).toList();
        if (travelers.stream().anyMatch(person -> person == null || person.dateOfBirth() == null
                || person.dateOfBirth().isAfter(offer.travelDate()))) {
            throw error(HttpStatus.BAD_REQUEST, "Invalid or unavailable traveler");
        }
        if (travelers.stream().map(CheckoutStore.Passenger::id).distinct().count() != travelers.size()) {
            throw error(HttpStatus.BAD_REQUEST, "Duplicate traveler");
        }
        List<Map<String, Object>> supplierGuests = kind == Kind.FLIGHT
                ? flightPassengers(request, offer, price, travelers)
                : hotelGuests(request, offer, travelers);
        byte[] privateSnapshot = json.writeValueAsBytes(Map.of("travelers", travelers,
                "assignments", request.travelers(), "supplierGuests", supplierGuests));
        byte[] encrypted;
        try {
            encrypted = encryption.encrypt(user, key, privateSnapshot);
        } finally {
            Arrays.fill(privateSnapshot, (byte) 0);
        }
        Long id = store.insert(user, kind.name(), key, fingerprint, offer.reference(), financialQuote.sellingPrice(),
                price.currency(), offer.itinerary(), encrypted, encryption.keyId());
        if (id == null) {
            replay = store.replay(user, key);
            if (replay != null) return new Claim(match(replay, fingerprint), null);
            throw error(HttpStatus.CONFLICT, "Offer already has a booking attempt");
        }
        if (kind == Kind.FLIGHT) {
            store.jdbc().update("INSERT INTO flight_bookings(booking_id,flight_offer_id) VALUES (?,?)", id, offer.id());
        } else {
            store.jdbc().update("INSERT INTO hotel_bookings(booking_id,hotel_offer_id) VALUES (?,?)", id, offer.id());
        }
        for (var person : travelers) {
            store.jdbc().update("INSERT INTO booking_travelers(booking_id,traveler_id) VALUES (?,?)", id, person.id());
        }
        store.event(id, "SUBMITTING");
        store.attempt(id, offer.provider(), "BOOK");
        finance.snapshot(id, financialQuote);
        payments.authorizeCheckout(id, financialQuote.sellingPrice(), price.currency());
        if (kind == Kind.FLIGHT) {
            store.jdbc().update("""
                    UPDATE checkout_sessions SET state='COMPLETED',resume_digest=NULL,resume_expires_at=NULL
                    WHERE user_id=? AND state='OPEN' AND kind='FLIGHT' AND offer_reference=?
                    """, user, request.offerReference());
        } else {
            store.jdbc().update("""
                    UPDATE checkout_sessions SET state='COMPLETED',resume_digest=NULL,resume_expires_at=NULL
                    WHERE user_id=? AND state='OPEN' AND kind='HOTEL' AND prebook_session=?
                    """, user, request.prebookSessionId());
        }
        Map<String, Object> body = kind == Kind.FLIGHT
                ? Map.of("selected_offers", List.of(offer.reference()), "type", "instant", "passengers", supplierGuests,
                        "metadata", Map.of("laylatrip_booking_id", Long.toString(id)),
                        "payments", List.of(Map.of("type", "balance", "amount", price.amount().toPlainString(),
                                "currency", price.currency())))
                : Map.of("prebookId", offer.reference(), "clientReference", "laylatrip-sandbox-" + id,
                        "guests", supplierGuests, "holder", contact(travelers.getFirst()),
                        "payment", Map.of("method", "ACC_CREDIT_CARD"));
        return new Claim(id, body);
    }

    private List<Map<String, Object>> flightPassengers(BookingRequest request, CheckoutStore.Offer offer,
            Preparation price, List<CheckoutStore.Passenger> travelers) {
        JsonNode passengers = price.passengers();
        if (!passengers.isArray() || passengers.size() != travelers.size() || travelers.size() > 9) {
            throw error(HttpStatus.CONFLICT, "Supplier passenger list does not match");
        }
        List<Map<String, Object>> ordered = new ArrayList<>();
        List<Map<String, Object>> adults = new ArrayList<>();
        List<String> infants = new ArrayList<>();
        Set<String> references = new HashSet<>();
        for (int index = 0; index < travelers.size(); index++) {
            var person = travelers.get(index);
            var input = request.travelers().get(index);
            var passenger = passengers.get(index);
            int age = Period.between(person.dateOfBirth(), offer.travelDate()).getYears();
            String reference = passenger.path("id").asText();
            JsonNode quotedAge = passenger.path("age");
            boolean ageMatches = quotedAge.isIntegralNumber() ? quotedAge.asInt() == age
                    : age >= 18 && "adult".equals(passenger.path("type").asText());
            if (input.room() != null || input.title() == null || input.gender() == null || input.phone() == null
                    || !ageMatches || !reference.matches("pas_[A-Za-z0-9]+") || !references.add(reference)) {
                throw error(HttpStatus.BAD_REQUEST, "Traveler does not match the offered passenger slot");
            }
            Map<String, Object> entry = new LinkedHashMap<>(Map.of("id", reference, "given_name", person.firstName(),
                    "family_name", person.lastName(), "born_on", person.dateOfBirth().toString(),
                    "email", person.email(), "title", input.title(), "gender", input.gender(), "phone_number", input.phone()));
            ordered.add(entry);
            if (age >= 18) adults.add(entry);
            if (age < 2) infants.add(reference);
        }
        if (adults.size() < infants.size()) throw error(HttpStatus.BAD_REQUEST, "Infants require accompanying adults");
        for (int index = 0; index < infants.size(); index++) {
            adults.get(index).put("infant_passenger_id", infants.get(index));
        }
        return ordered;
    }

    private List<Map<String, Object>> hotelGuests(BookingRequest request, CheckoutStore.Offer offer,
            List<CheckoutStore.Passenger> travelers) {
        JsonNode rooms = offer.occupancies();
        if (rooms == null || !rooms.isArray() || rooms.isEmpty()) {
            throw error(HttpStatus.CONFLICT, "Search again to obtain verified room occupancies");
        }
        List<Map<String, Object>> guests = new ArrayList<>();
        for (int room = 1; room <= rooms.size(); room++) {
            int adultCount = 0;
            CheckoutStore.Passenger primary = null;
            List<Integer> ages = new ArrayList<>();
            for (int index = 0; index < travelers.size(); index++) {
                var input = request.travelers().get(index);
                if (input.room() == null || input.room() > rooms.size() || input.room() < 1) {
                    throw error(HttpStatus.BAD_REQUEST, "Invalid room assignment");
                }
                if (input.room() != room) continue;
                var person = travelers.get(index);
                int age = Period.between(person.dateOfBirth(), offer.travelDate()).getYears();
                if (age >= 18) {
                    adultCount++;
                    if (primary == null) primary = person;
                } else {
                    ages.add(age);
                }
            }
            List<Integer> expected = new ArrayList<>();
            rooms.get(room - 1).path("children").forEach(child -> expected.add(child.asInt()));
            Collections.sort(ages);
            Collections.sort(expected);
            if (primary == null || adultCount != rooms.get(room - 1).path("adults").asInt() || !ages.equals(expected)) {
                throw error(HttpStatus.BAD_REQUEST, "Travelers do not match the quoted occupancy");
            }
            Map<String, Object> entry = new HashMap<>(contact(primary));
            entry.put("occupancyNumber", room);
            guests.add(entry);
        }
        if (Period.between(travelers.getFirst().dateOfBirth(), offer.travelDate()).getYears() < 18) {
            throw error(HttpStatus.BAD_REQUEST, "First traveler must be an adult booking holder");
        }
        return guests;
    }

    private static Map<String, Object> contact(CheckoutStore.Passenger traveler) {
        return Map.of("firstName", traveler.firstName(), "lastName", traveler.lastName(), "email", traveler.email());
    }

    BookingResponse detail(long user, long id) {
        var booking = store.detail(user, id);
        if (booking == null) throw error(HttpStatus.NOT_FOUND, "Booking not found");
        return booking;
    }

    List<BookingResponse> list(long user, long before) { return store.list(user, before); }

    List<CheckoutStore.Event> history(long user, long id) {
        detail(user, id);
        return store.history(id);
    }

    BookingResponse reconcile(long user, long id) {
        var booking = detail(user, id);
        boolean cancellation = booking.status().startsWith("CANCEL_");
        if (!Set.of("SUBMITTING", "UNKNOWN", "CANCEL_PENDING", "CANCEL_UNKNOWN").contains(booking.status())) {
            return booking;
        }
        var attempt = store.lastAttempt(id, cancellation ? "CANCEL" : "BOOK");
        if (attempt == null) return booking;
        Kind kind = Kind.valueOf(booking.type());
        boolean pending = Set.of("SUBMITTING", "CANCEL_PENDING").contains(booking.status());
        if (pending && attempt.requested().plusSeconds(120).isAfter(Instant.now())) {
            return booking;
        }
        if (cancellation) {
            boolean confirmed = false;
            try {
                var supplier = provider.lookup(kind, attempt.reference());
                confirmed = kind == Kind.FLIGHT
                        ? !supplier.path("cancelled_at").asText("").isBlank()
                        : Set.of("CANCELLED", "CANCELLED_WITH_CHARGES").contains(supplier.path("status").asText());
            } catch (RuntimeException ignored) {
                // No conclusive read-only supplier evidence.
            }
            finishCancellation(id, booking.status(), confirmed);
        } else if (attempt.reference() != null) {
            verifyBooking(booking, kind, attempt.reference());
        } else {
            finishBooking(id, kind, booking.status(), "UNKNOWN", null, null);
        }
        return detail(user, id);
    }

    private void verifyBooking(BookingResponse booking, Kind kind, String reference) {
        String confirmation;
        try {
            confirmation = provider.verify(kind, reference, finance.supplierQuote(booking.id(), booking.amount()), booking.currency());
        } catch (RuntimeException failure) {
            confirmation = null;
        }
        finishBooking(booking.id(), kind, booking.status(), confirmation == null ? "UNKNOWN" : "CONFIRMED",
                reference, confirmation);
    }

    private void finishBooking(long id, Kind kind, String expected, String state, String reference, String confirmation) {
        if (expected.equals(state)) return;
        tx.executeWithoutResult(transaction -> {
            if (!store.transition(id, expected, state)
                    && !("SUBMITTING".equals(expected) && !"UNKNOWN".equals(state)
                         && store.transition(id, "UNKNOWN", state))) return;
            store.attemptOutcome(id, "BOOK", state, reference);
            if ("CONFIRMED".equals(state)) {
                String sql = kind == Kind.FLIGHT
                        ? "UPDATE flight_bookings SET provider_booking_reference=?,confirmation_reference=? WHERE booking_id=?"
                        : "UPDATE hotel_bookings SET provider_booking_reference=?,confirmation_number=? WHERE booking_id=?";
                store.jdbc().update(sql, reference, confirmation, id);
                payments.bookingOutcome(id, "CONFIRMED");
                notifications.confirmed(id, kind == Kind.FLIGHT);
            } else if ("REJECTED".equals(state)) {
                payments.bookingOutcome(id, "REJECTED");
            }
        });
    }

    BookingResponse cancel(long user, long id, String approvedQuote, boolean acceptedHotelCharges) {
        var booking = detail(user, id);
        if (!"CONFIRMED".equals(booking.status())) throw error(HttpStatus.CONFLICT, "Booking cannot be canceled in its current state");
        var booked = store.lastAttempt(id, "BOOK");
        if (booked == null || booked.reference() == null) throw error(HttpStatus.CONFLICT, "Supplier reference unavailable");
        Kind kind = Kind.valueOf(booking.type());
        validateCancellation(kind, id, booked.reference(), approvedQuote, acceptedHotelCharges);
        tx.executeWithoutResult(transaction -> {
            if (!store.transition(id, "CONFIRMED", "CANCEL_PENDING")) {
                throw error(HttpStatus.CONFLICT, "Booking changed during cancellation");
            }
            store.attempt(id, booked.provider(), "CANCEL");
            store.attemptOutcome(id, "CANCEL", "PENDING", booked.reference());
        });
        boolean canceled;
        try {
            canceled = provider.cancel(kind, booked.reference(), approvedQuote);
        } catch (RuntimeException uncertain) {
            canceled = false;
        }
        finishCancellation(id, "CANCEL_PENDING", canceled);
        return detail(user, id);
    }

    private void finishCancellation(long id, String from, boolean confirmed) {
        String to = confirmed ? "CANCELED" : "CANCEL_UNKNOWN";
        if (to.equals(from)) return;
        tx.executeWithoutResult(transaction -> {
            if (!store.transition(id, from, to)
                    && !(confirmed && "CANCEL_PENDING".equals(from) && store.transition(id,"CANCEL_UNKNOWN",to))) return;
            store.attemptOutcome(id, "CANCEL", confirmed ? "CANCELED" : "UNKNOWN", null);
            if (confirmed) {
                payments.bookingOutcome(id, "CANCELED");
                notifications.canceled(id);
            }
        });
    }

    record CancellationQuote(String quote, BigDecimal refundAmount, String currency, String refundTo,
            Instant expiresAt, String policy) {}

    CancellationQuote cancellationQuote(long user, long id) {
        var booking = detail(user, id);
        var attempt = store.lastAttempt(id, "BOOK");
        if (!"CONFIRMED".equals(booking.status()) || attempt == null || attempt.reference() == null) {
            throw error(HttpStatus.CONFLICT, "Cancellation is unavailable");
        }
        Kind kind = Kind.valueOf(booking.type());
        if (kind == Kind.HOTEL) return hotelPolicy(attempt.reference());
        var existing = storedQuote(id);
        if (existing != null) return existing;
        int claimed = store.jdbc().update("""
                INSERT INTO booking_cancellation_quotes(booking_id,expires_at)
                VALUES (?, CURRENT_TIMESTAMP + INTERVAL '2 minutes')
                ON CONFLICT (booking_id) DO UPDATE SET quote_reference=NULL, refund_amount=NULL,
                    currency=NULL,refund_to=NULL,expires_at=EXCLUDED.expires_at
                WHERE booking_cancellation_quotes.expires_at <= CURRENT_TIMESTAMP
                """, id);
        if (claimed == 0) throw error(HttpStatus.CONFLICT, "Cancellation quote is pending");
        try {
            var quote = provider.flightCancellationQuote(attempt.reference());
            String reference = quote.path("id").asText();
            var expires = Instant.parse(quote.path("expires_at").asText());
            var refund = new BigDecimal(quote.path("refund_amount").asText());
            String currency = quote.path("refund_currency").asText();
            String refundTo = quote.path("refund_to").asText();
            if (!reference.matches("[A-Za-z0-9_-]{1,200}") || !expires.isAfter(Instant.now())
                    || !ProviderMoney.fitsOfferStorage(refund, currency) || !refundTo.matches("[a-z_]{1,64}")
                    || !quote.path("confirmed_at").isNull()) {
                throw new IllegalStateException("Invalid supplier quote");
            }
            store.jdbc().update("""
                    UPDATE booking_cancellation_quotes SET quote_reference=?, refund_amount=?,
                        currency=?, refund_to=?, expires_at=? WHERE booking_id=?
                    """, reference, refund, currency, refundTo, expires.atOffset(java.time.ZoneOffset.UTC), id);
            return new CancellationQuote(reference, refund, currency, refundTo, expires, null);
        } catch (ResponseStatusException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw error(HttpStatus.BAD_GATEWAY, "Supplier cancellation quote unavailable");
        }
    }

    private CancellationQuote storedQuote(long id) {
        return store.jdbc().query("""
                SELECT * FROM booking_cancellation_quotes
                WHERE booking_id=? AND quote_reference IS NOT NULL AND expires_at>CURRENT_TIMESTAMP
                """, (rs, row) -> new CancellationQuote(rs.getString("quote_reference"),
                rs.getBigDecimal("refund_amount"), rs.getString("currency"), rs.getString("refund_to"),
                rs.getObject("expires_at", java.time.OffsetDateTime.class).toInstant(), null),
                id).stream().findFirst().orElse(null);
    }

    private void validateCancellation(Kind kind, long id, String reference, String quote, boolean acceptCharges) {
        CancellationQuote current = kind == Kind.FLIGHT ? storedQuote(id) : hotelPolicy(reference);
        if (current == null || !current.quote().equals(quote) || (kind == Kind.HOTEL && !acceptCharges)) {
            throw error(HttpStatus.CONFLICT, "Current cancellation terms require approval");
        }
    }

    private CancellationQuote hotelPolicy(String reference) {
        JsonNode booking;
        try {
            booking = provider.lookup(Kind.HOTEL, reference);
        } catch (RuntimeException ex) {
            throw error(HttpStatus.BAD_GATEWAY, "Supplier cancellation policy unavailable");
        }
        String status = booking.path("status").asText();
        JsonNode policy = booking.path("cancellationPolicies");
        if (!policy.isObject() && booking.path("cancelPolicies").isTextual()) {
            try {
                policy = json.readTree(booking.path("cancelPolicies").asText());
            } catch (RuntimeException ex) {
                throw error(HttpStatus.CONFLICT, "Supplier cancellation policy is unsupported");
            }
        }
        String tag = policy.path("refundableTag").asText(booking.path("tag").asText());
        if (!"CONFIRMED".equals(status) || !Set.of("RFN", "NRFN").contains(tag)) {
            throw error(HttpStatus.CONFLICT, "Supplier cancellation policy is unavailable");
        }
        String information = policy.path("cancelPolicyInfos").isArray()
                ? policy.path("cancelPolicyInfos").toString() : "[]";
        String key = UUID.nameUUIDFromBytes((reference + tag + information).getBytes(StandardCharsets.UTF_8)).toString();
        return new CancellationQuote(key, null, null, null, null, tag + " " + information);
    }

    private static void validateReferences(Kind kind, BookingRequest request) {
        boolean flight = kind == Kind.FLIGHT && request.prebookSessionId() == null
                && request.offerReference() != null && request.offerReference().matches("off_[A-Za-z0-9]{1,200}");
        boolean hotel = kind == Kind.HOTEL && request.prebookSessionId() != null && request.offerReference() == null;
        if (!flight && !hotel) throw error(HttpStatus.BAD_REQUEST, "Invalid offer reference");
    }

    private static void checkExpiry(Instant deadline) {
        if (deadline == null || !deadline.isAfter(Instant.now())) throw error(HttpStatus.GONE, "Offer expired");
    }

    private static long match(CheckoutStore.Replay replay, byte[] fingerprint) {
        if (!MessageDigest.isEqual(replay.fingerprint(), fingerprint)) {
            throw error(HttpStatus.CONFLICT, "Idempotency key was used for another request");
        }
        return replay.id();
    }

    private byte[] fingerprint(Kind kind, BookingRequest request) {
        var normalized = new BookingRequest(request.offerReference(), request.prebookSessionId(),
                request.approvedAmount().stripTrailingZeros(), request.approvedCurrency(), request.travelers());
        try {
            var hash = MessageDigest.getInstance("SHA-256");
            hash.update(kind.name().getBytes(StandardCharsets.UTF_8));
            return hash.digest(json.writeValueAsBytes(normalized));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 unavailable");
        }
    }

    static ResponseStatusException error(HttpStatus status, String message) {
        return new ResponseStatusException(status, message);
    }
}
