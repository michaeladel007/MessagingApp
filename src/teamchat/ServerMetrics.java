package teamchat; // الكلاس تابع لنفس الـpackage اللي فيها باقي كود المشروع.

import java.util.concurrent.atomic.AtomicInteger; // عداد int يمكن تحديثه بأمان من أكتر من thread.
import java.util.concurrent.atomic.AtomicLong; // نفس الفكرة باستخدام long لاستيعاب أعداد أكبر.

// مسؤولية الكلاس: تجميع إحصائيات السيرفر وتجهيزها بصيغة JSON للعرض والمراقبة.
// العدادات بتبدأ من الصفر مع كل تشغيل؛ الكلاس نفسه مش بيحفظ إحصائياته على الديسك.
// Atomic بتحمي كل عملية على عداد واحد من تداخل الـthreads، من غير synchronized هنا.
public class ServerMetrics {
    private final long startMs = System.currentTimeMillis(); // وقت إنشاء الكائن بالمللي ثانية؛ بنستخدمه لحساب مدة التشغيل.
    // private: الاستخدام من داخل الكلاس. final: مرجع العداد ثابت، لكن قيمته الداخلية بتتغير.
    private final AtomicInteger activeConnections = new AtomicInteger(0); // عدد اتصالات SSE المفتوحة؛ مش عدد المستخدمين المختلفين.
    private final AtomicLong totalMessages = new AtomicLong(0); // عدد الرسائل الجديدة اللي السيرفر قبلها في التشغيل الحالي.
    private final AtomicLong customCount = new AtomicLong(0); // عدد الرسائل المقبولة باستخدام بروتوكول CUSTOM.
    private final AtomicLong jsonCount = new AtomicLong(0); // عدد الرسائل المقبولة باستخدام بروتوكول JSON.
    private final AtomicLong wireBytes = new AtomicLong(0); // مجموع أحجام الـpayload؛ من غير HTTP/SSE headers أو نسخ الإرسال لكل مستقبل.

    public void onConnect() { // السيرفر بيناديها لما يضيف اتصال SSE جديد.
        activeConnections.incrementAndGet(); // تزود العداد بواحد في عملية atomic؛ القيمة الجديدة المرجعة مش محتاجينها هنا.
    }

    public void onDisconnect() { // السيرفر بيناديها لما يزيل اتصال SSE من الاتصالات النشطة.
        activeConnections.updateAndGet(v -> Math.max(0, v - 1)); // v هي القيمة الحالية؛ نقص واحد مع منع العدد من النزول تحت صفر، في عملية atomic.
    }

    public void onMessage(String protocol, int bytes) { // بتتنده مرة لكل رسالة جديدة محفوظة؛ bytes هو حجم الـpayload بصيغة البروتوكول وبترميز UTF-8.
        totalMessages.incrementAndGet(); // تزود إجمالي الرسائل بواحد؛ إعادة إرسال التاريخ مش بتستدعي الميثود دي.
        wireBytes.addAndGet(bytes); // تضيف حجم الرسالة مرة واحدة؛ ده مش قياس لكل ترافيك الشبكة.
        if ("JSON".equalsIgnoreCase(protocol)) { // مقارنة من غير حساسية لحالة الحروف؛ كتابة JSON الأول تمنع خطأ لو protocol كانت null.
            jsonCount.incrementAndGet(); // الرسالة دي تتضاف لعداد JSON.
        } else { // غير JSON بيتحسب CUSTOM؛ السيرفر بيتحقق من البروتوكول قبل ما ينادي الميثود.
            customCount.incrementAndGet(); // الرسالة دي تتضاف لعداد CUSTOM.
        }
    }

    public String toJson(int storedCount) { // storedCount جاي من ChatRepository، وممكن يشمل رسائل محفوظة من تشغيلات سابقة.
        long seconds = Math.max(1L, (System.currentTimeMillis() - startMs) / 1000L); // مدة التشغيل بثواني كاملة؛ أقل قيمة 1 عشان نمنع القسمة على صفر.
        double rate = (double) totalMessages.get() / seconds; // متوسط الرسائل في الثانية من بداية التشغيل؛ التحويل لـdouble يمنع فقد الجزء العشري في القسمة.
        // get() بتقرأ قيمة العداد بأمان. كل قراءة آمنة لوحدها، لكن كل القيم مش بتتقري في لحظة واحدة.
        return "{" // بداية JSON object؛ الميثود بترجع String ومش بتبعت الرد على الشبكة بنفسها.
                + "\"activeConnections\":" + activeConnections.get() + "," // عدد اتصالات SSE النشطة حاليًا.
                + "\"totalMessages\":" + totalMessages.get() + "," // عدد الرسائل المقبولة في التشغيل الحالي.
                + "\"storedMessages\":" + storedCount + "," // إجمالي الرسائل الموجودة في مستودع الرسائل، بما فيها التاريخ المحفوظ.
                + "\"customCount\":" + customCount.get() + "," // عدد رسائل CUSTOM في التشغيل الحالي.
                + "\"jsonCount\":" + jsonCount.get() + "," // عدد رسائل JSON في التشغيل الحالي.
                + "\"wireBytes\":" + wireBytes.get() + "," // مجموع أحجام الـpayload للرسائل الجديدة المقبولة.
                + "\"messagesPerSec\":" + String.format(java.util.Locale.ROOT, "%.2f", rate) // رقم عشري بمنزلتين؛ ROOT تثبت النقطة العشرية عشان JSON يبقى صحيح.
                + "}"; // إغلاق JSON object؛ السيرفر بيستخدم النص في /metrics وأحداث metrics على SSE.
    }
}
