package dungntth08581.controller;

import dungntth08581.service.OrderService;
import dungntth08581.service.PaymentService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

/** Releases pending checkout reservations when the 15-minute PayOS link expires. */
@WebListener
public class PayOSExpiryListener implements ServletContextListener {
    private ScheduledExecutorService scheduler;
    @Override public void contextInitialized(ServletContextEvent event){
        ThreadFactory factory=r->{Thread t=new Thread(r,"gearzone-payos-expiry");t.setDaemon(true);return t;};
        scheduler=Executors.newSingleThreadScheduledExecutor(factory);
        scheduler.scheduleWithFixedDelay(()->{
            try{new PaymentService().reconcileExpiredPayOsPayments();new OrderService().releaseExpiredOrders();}
            catch(Exception e){System.err.println("[PayOS] Expiry sweep failed: "+e.getMessage());}
        },15,30,TimeUnit.SECONDS);
    }
    @Override public void contextDestroyed(ServletContextEvent event){
        if(scheduler!=null)scheduler.shutdownNow();
    }
}