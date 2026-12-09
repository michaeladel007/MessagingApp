package teamchat; // الكلاس تابع لنفس الـpackage اللي فيها باقي كود المشروع.

import java.util.concurrent.atomic.AtomicInteger; // عداد int يمكن تحديثه بأمان من أكتر من thread.

// مسؤولية الكلاس: متابعة عدد اتصالات SSE النشطة على السيرفر.
// العدادات بتبدأ من الصفر مع كل تشغيل؛ الكلاس نفسه مش بيحفظ إحصائياته على الديسك.
// Atomic بتحمي كل عملية على عداد واحد من تداخل الـthreads، من غير synchronized هنا.
public class ServerMetrics {
    // private: الاستخدام من داخل الكلاس. final: مرجع العداد ثابت، لكن قيمته الداخلية بتتغير.
    private final AtomicInteger activeConnections = new AtomicInteger(0); // عدد اتصالات SSE المفتوحة؛ مش عدد المستخدمين المختلفين.

    public void onConnect() { // السيرفر بيناديها لما يضيف اتصال SSE جديد.
        activeConnections.incrementAndGet(); // تزود العداد بواحد في عملية atomic؛ القيمة الجديدة المرجعة مش محتاجينها هنا.
    }

    public void onDisconnect() { // السيرفر بيناديها لما يزيل اتصال SSE من الاتصالات النشطة.
        activeConnections.updateAndGet(v -> Math.max(0, v - 1)); // v هي القيمة الحالية؛ نقص واحد مع منع العدد من النزول تحت صفر، في عملية atomic.
    }
}

