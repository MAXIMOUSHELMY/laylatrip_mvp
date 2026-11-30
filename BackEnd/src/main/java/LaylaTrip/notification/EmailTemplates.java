package LaylaTrip.notification;

import org.springframework.web.util.HtmlUtils;

final class EmailTemplates {
    enum Template {
        WELCOME("Welcome to LaylaTrip","أهلاً بك في ليلى تريب"),
        VERIFY("Verify your account","فعّل حسابك"),
        OTP("Your verification code","رمز التحقق"),
        RESET("Reset your password","إعادة تعيين كلمة المرور"),
        PASSWORD_CHANGED("Password changed","تم تغيير كلمة المرور"),
        FLIGHT_CONFIRMED("Flight booking confirmed","تم تأكيد حجز الرحلة"),
        HOTEL_CONFIRMED("Hotel booking confirmed","تم تأكيد حجز الفندق"),
        PAYMENT_CONFIRMED("Payment confirmation","تأكيد الدفع"),
        CANCELED("Booking canceled","تم إلغاء الحجز"),
        REFUND("Refund notification","إشعار الاسترداد"),
        TRIP_REMINDER("Upcoming trip","رحلة قادمة"),
        STAFF_INVITE("Accept staff invitation","قبول دعوة فريق العمل"),
        CHECKOUT("Continue checkout","أكمل خطوات الحجز");
        final String en;
        final String ar;
        Template(String en, String ar) { this.en = en; this.ar = ar; }
    }

    record Rendered(String subject, String html) {}

    static Rendered render(String template, String language, String detail) {
        var selected = Template.valueOf(template);
        boolean arabic = "ar".equals(language);
        String heading = arabic ? selected.ar : selected.en;
        String body;
        if (selected == Template.CHECKOUT || selected == Template.STAFF_INVITE) {
            body = "<p><a href=\"" + HtmlUtils.htmlEscape(detail) + "\">" + heading + "</a></p>"
                    + (selected == Template.CHECKOUT ? "<p>" + (arabic ? "السعر والتوافر يخضعان لإعادة التحقق."
                    : "Price and availability will be checked again.") + "</p>" : "");
        } else if (selected == Template.VERIFY || selected == Template.OTP || selected == Template.RESET) {
            body = "<p dir=\"ltr\">" + HtmlUtils.htmlEscape(detail) + "</p><p>"
                    + (arabic ? "الرمز صالح لمدة ٦٠ ثانية." : "This code expires after 60 seconds.") + "</p>";
        } else {
            String label = switch (selected) {
                case FLIGHT_CONFIRMED, HOTEL_CONFIRMED, PAYMENT_CONFIRMED, CANCELED, REFUND, TRIP_REMINDER ->
                    arabic ? "إشعار تجريبي. راجع التفاصيل في حسابك." : "Sandbox notification. View details in your account.";
                default -> arabic ? "راجع إعدادات حسابك في ليلى تريب." : "Review your account settings in LaylaTrip.";
            };
            body = "<p>" + label + "</p>";
        }
        return new Rendered(heading, "<html lang=\"" + (arabic ? "ar" : "en") + "\" dir=\""
                + (arabic ? "rtl" : "ltr") + "\"><body><h1>" + heading + "</h1>" + body + "</body></html>");
    }
}
