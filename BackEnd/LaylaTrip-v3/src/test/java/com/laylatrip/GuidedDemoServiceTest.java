package com.laylatrip;

import com.laylatrip.assistant.GuidedDemoService;
import com.laylatrip.catalog.CatalogService;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GuidedDemoServiceTest {
    private final GuidedDemoService planner = new GuidedDemoService(new CatalogService());

    @Test void englishInvestorScenarioReturnsAlternativesAndCorrectMath() {
        var response = planner.guide("Travel from Cairo to Dubai for 5 days, budget 20000 EGP. Flight and hotel.", null);
        assertEquals("GUIDED_INVESTOR_DEMO_NO_LLM", response.mode());
        assertEquals("DXB", response.context().destination());
        assertEquals(4, response.plan().nights());
        assertEquals(17500, response.plan().totalEgp());
        assertTrue(response.plan().withinBudget());
        assertEquals(3, response.alternatives().size());
    }

    @Test void arabicScenarioUnderstandsTwoTravelersArabicNumbersAndBudget() {
        var response = planner.guide("عايز أسافر من القاهرة لدبي ٥ أيام مع مراتي وميزانيتي ٣٠ ألف جنيه طيران وفندق", null);
        assertEquals(2, response.plan().travelers());
        assertEquals(23600, response.plan().totalEgp());
        assertEquals(Long.valueOf(30000), response.context().budgetEgp());
    }

    @Test void colloquialEgyptianSpouseIsNotMistakenForOneTraveler() {
        var response = planner.guide("انا مسافر انا مراتي رحله لمده 3 ايام دبي ومعيا 14 الف جنيه عايز ك تظبطني", null);
        assertNotNull(response.plan());
        assertEquals(2, response.plan().travelers());
        assertEquals(2, response.plan().nights());
        assertEquals(12200, response.plan().flightTotalEgp());
        assertEquals(5700, response.plan().hotelTotalEgp());
        assertEquals(17900, response.plan().totalEgp());
        assertEquals(Long.valueOf(14000), response.plan().budgetEgp());
        assertFalse(response.plan().withinBudget());
        assertEquals(Long.valueOf(-3900), response.plan().differenceToBudgetEgp());
    }

    @Test void spouseExpressionsAndFollowUpRemainTwoTravelers() {
        for (String wording : java.util.List.of(
                "أنا ومراتي", "انا و مراتي", "انا مراتي", "معايا مراتي", "أنا وزوجتي", "my wife and I")) {
            var response = planner.guide(wording + " دبي 3 أيام وميزانيتي 30000 جنيه", null);
            assertNotNull(response.plan(), wording);
            assertEquals(2, response.plan().travelers(), wording);
        }
        var initial = planner.guide("أنا ومراتي دبي 3 أيام وميزانيتي 30000 جنيه", null);
        var changed = planner.guide("خلي الميزانية ٢٥ ألف", initial.context());
        assertEquals(2, changed.plan().travelers());
        assertEquals(17900, changed.plan().totalEgp());
    }

    @Test void explicitTravelerCountTakesPrecedence() {
        var response = planner.guide("3 مسافرين إلى دبي 3 أيام بميزانية 50000 جنيه", null);
        assertNotNull(response.plan());
        assertEquals(3, response.plan().travelers());
    }

    @Test void followUpRemembersDestinationAndModifiesBudget() {
        var first = planner.guide("Cairo to Dubai for 5 days budget 20000 EGP flight and hotel", null);
        var second = planner.guide("Make my budget 25000 EGP", first.context());
        assertEquals("DXB", second.context().destination());
        assertEquals(4, second.context().nights());
        assertEquals(Long.valueOf(25000), second.context().budgetEgp());
    }


    @Test void hardBudgetFollowUpOffersHonestAffordableAlternativeWithoutChangingOriginalTrip() {
        var first = planner.guide("انا ومراتي دبي 3 أيام وميزانيتي 14 ألف جنيه", null);
        var second = planner.guide("طيب أنا معايا 14 ألف بس، شوفلي حل مناسب ليا أنا ومراتي، ومش عايز أزود الميزانية", first.context());
        assertTrue(second.context().budgetLocked());
        assertEquals("DXB", second.context().destination());
        assertEquals(2, second.context().nights());
        assertEquals(2, second.context().travelers());
        assertEquals(14000L, second.context().budgetEgp());
        assertFalse(second.plan().withinBudget());
        assertEquals(17900, second.plan().totalEgp());
        assertTrue(second.reply().contains("15050")); // Even 1 night in Dubai is over.
        assertTrue(second.reply().contains("13900")); // Istanbul, 1 night, two travelers.
        assertTrue(second.reply().contains("إسطنبول") || second.reply().contains("Istanbul"));
        assertFalse(second.nextPrompts().stream().anyMatch(x -> x.contains("٢٥ ألف") || x.contains("25000")));
    }

    @Test void budgetChangeRequiresExplicitUserActionAndAlternativeCanBeChosen() {
        var start = planner.guide("أنا ومراتي دبي 3 أيام وميزانيتي 14 ألف", null);
        var locked = planner.guide("مش عايز أزود الميزانية", start.context());
        var proposed = planner.guide("عايز إسطنبول لمدة يومين", locked.context());
        assertEquals("IST", proposed.context().destination());
        assertEquals(1, proposed.context().nights());
        assertEquals(2, proposed.context().travelers());
        assertTrue(proposed.plan().withinBudget());
        assertEquals(13900, proposed.plan().totalEgp());
        assertTrue(proposed.context().budgetLocked());
        var raised = planner.guide("خلي الميزانية 25 ألف", locked.context());
        assertFalse(raised.context().budgetLocked());
    }

    @Test void explicitApprovalChangesDubaiToIstanbulAndEnablesCheckout() {
        var start = planner.guide("أنا ومراتي دبي 3 أيام وميزانيتي 14 ألف", null);
        var locked = planner.guide("مش عايز أزود الميزانية", start.context());
        var approved = planner.guide("تمام، أنا موافق نغيّر الوجهة لإسطنبول بدل دبي. عايز أسافر أنا ومراتي لمدة يومين، والميزانية تفضل 14 ألف جنيه. وريني تفاصيل الطيران والفندق وخليني أحجز الرحلة كلها مع بعض.", locked.context());
        assertEquals("IST", approved.context().destination());
        assertEquals(2, approved.context().travelers());
        assertEquals(2, approved.context().days());
        assertEquals(1, approved.context().nights());
        assertEquals(14000L, approved.context().budgetEgp());
        assertTrue(approved.context().budgetLocked());
        assertTrue(approved.plan().withinBudget());
        assertEquals(13900L, approved.plan().totalEgp());
        assertEquals(100L, approved.plan().differenceToBudgetEgp());
        assertTrue(approved.alternatives().stream().anyMatch(a -> a.withinBudget()));
    }

    @Test void changeDestinationResolvesBothCityMentionsWithoutReversingThem() {
        var old = planner.guide("عايز أروح دبي 3 أيام بميزانية 30000 جنيه", null);
        for (String wording : java.util.List.of(
                "عايز إسطنبول بدل دبي لمدة يومين",
                "بدل دبي، خلينا إسطنبول لمدة يومين",
                "غير الوجهة من دبي إلى إسطنبول لمدة يومين",
                "Istanbul instead of Dubai for 2 days",
                "Switch to Istanbul instead of Dubai for 2 days")) {
            var reply = planner.guide(wording, old.context());
            assertEquals("IST", reply.context().destination(), wording);
            assertEquals(1, reply.context().nights(), wording);
        }
        var stay = planner.guide("لا، خلينا نفضل على دبي", old.context());
        assertEquals("DXB", stay.context().destination());
        var reverse = planner.guide("دبي بدل إسطنبول لمدة 3 أيام", old.context());
        assertEquals("DXB", reverse.context().destination());
    }

    @Test void fixedEnglishBudgetAlsoReceivesNoFakeDiscount() {
        var first = planner.guide("Cairo to Dubai, 3 days, 2 travelers, budget 14000 EGP", null);
        var response = planner.guide("My budget is fixed, I cannot increase it", first.context());
        assertTrue(response.context().budgetLocked());
        assertTrue(response.reply().contains("17900"));
        assertTrue(response.reply().contains("13900"));
    }

    @Test void missingNightsMustBeProvided() {
        var response = planner.guide("Cairo to Istanbul, budget 16000 EGP", null);
        assertNull(response.plan());
        assertTrue(response.reply().contains("How many nights"));
    }

    @Test void destinationWithNoFullDemoRouteDoesNotInventAnOffer() {
        var response = planner.guide("From Dubai to London, 4 nights budget 50000 EGP", null);
        assertNull(response.plan());
        assertTrue(response.alternatives().isEmpty());
    }
    @Test void multipleIndependentChangesKeepOtherTravelDetails() {
        var result = planner.guide("انا ومراتي دبي 3 ايام بميزانية 14 الف جنيه", null);
        result = planner.guide("مش عايز ازود الميزانية", result.context());
        assertTrue(result.context().budgetLocked());
        result = planner.guide("تمام اسطنبول بدل دبي يومين", result.context());
        assertEquals("IST", result.context().destination());
        assertEquals(13900L, result.plan().totalEgp());
        result = planner.guide("زود يوم كمان", result.context());
        assertEquals(3, result.context().days());
        assertEquals(2, result.context().travelers());
        result = planner.guide("ضيف شخص كمان", result.context());
        assertEquals(3, result.context().travelers());
        assertEquals(3, result.context().days());
        result = planner.guide("زود 2 يوم", result.context());
        assertEquals(5, result.context().days());
        assertEquals(3, result.context().travelers());
        result = planner.guide("خلي الميزانية 25 الف جنيه", result.context());
        assertEquals(25000L, result.context().budgetEgp());
        assertFalse(result.context().budgetLocked());
        result = planner.guide("خلينا دبي بدل اسطنبول", result.context());
        assertEquals("DXB", result.context().destination());
        assertEquals(5, result.context().days());
        assertEquals(3, result.context().travelers());
    }

    @Test void vagueIncreaseIsNotMistakenForPersonOrNewTrip() {
        var before = planner.guide("Cairo to Dubai 4 days 2 travelers budget 30000 EGP", null);
        var moreDays = planner.guide("زود يوم", before.context());
        assertEquals(5, moreDays.context().days());
        assertEquals(2, moreDays.context().travelers());
        var next = planner.guide("عايز فندق افخم", moreDays.context());
        assertEquals("PREMIUM", next.context().preference());
        assertEquals("DXB", next.context().destination());
        assertEquals(5, next.context().days());
    }

}
