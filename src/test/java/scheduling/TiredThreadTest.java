package scheduling;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public class TiredThreadTest {

    private TiredThread worker;
    private final int WORKER_ID = 1;
    private final double FATIGUE_FACTOR = 1.5;

    @BeforeEach
    void setUp() {
        worker = new TiredThread(WORKER_ID, FATIGUE_FACTOR);
        worker.start();
    }

    
     
     // Ensures tests don't hang if the worker gets stuck.
     
    @AfterEach
    void tearDown() throws InterruptedException {
        if (worker.isAlive()) {
            Thread terminator = new Thread(() -> worker.shutdown());
            terminator.start();
            terminator.join(500); // Wait 500ms for graceful shutdown
            
            if (terminator.isAlive()) {
                // If stuck, force kill
                terminator.interrupt();
                worker.interrupt();
            }
            worker.join(500);
        }
    }

    // --- 1. Basic Functionality Tests ---

    @Test
    void testInitialization() {
        assertEquals(WORKER_ID, worker.getWorkerId());
        assertEquals(0, worker.getTimeUsed());
        assertEquals(0.0, worker.getFatigue(), 0.001);
        assertFalse(worker.isBusy());
    }

    @Test
    void testRunSingleTask() throws InterruptedException {
        CountDownLatch latch = new CountDownLatch(1);
        
        worker.newTask(() -> {
            try {
                Thread.sleep(10);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } finally {
                latch.countDown();
            }
        });

        assertTrue(latch.await(1, TimeUnit.SECONDS), "Task did not finish in time");
        
        // FIX: Give the worker thread a moment to update the AtomicLong after task finishes
        Thread.sleep(20); 

        assertTrue(worker.getTimeUsed() > 0, "TimeUsed should be greater than 0");
        assertEquals(worker.getTimeUsed() * FATIGUE_FACTOR, worker.getFatigue(), 1e-9);
    }

    // --- 2. Correctness & Logic Tests ---

    @Test
    void testFatigueCalculationCorrectness() throws InterruptedException {
        TiredThread heavyWorker = new TiredThread(2, 2.0);
        heavyWorker.start();
        
        CountDownLatch latch = new CountDownLatch(1);
        
        heavyWorker.newTask(() -> {
            try { Thread.sleep(50); } catch (Exception e) {}
            latch.countDown();
        });
        
        latch.await();
        
        // FIX: Wait for stats update
        Thread.sleep(20);

        heavyWorker.shutdown();
        heavyWorker.join();

        long timeUsed = heavyWorker.getTimeUsed();
        assertTrue(timeUsed > 0, "Time used must be recorded");
        assertEquals(timeUsed * 2.0, heavyWorker.getFatigue(), 1e-9);
    }

    @Test
    void testIdleTimeTracking() throws InterruptedException {
        Thread.sleep(50); // Accumulate idle time
        
        CountDownLatch latch = new CountDownLatch(1);
        worker.newTask(latch::countDown);
        latch.await();
        
        assertTrue(worker.getTimeIdle() > 0);
    }

    // --- 3. Error Handling ---

    @Test
    void testNewTaskThrowsWhenBusy() throws InterruptedException {
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch finishLatch = new CountDownLatch(1);

        // 1. Give the worker a task that holds it busy
        worker.newTask(() -> {
            startLatch.countDown();
            try {
                finishLatch.await(); // Block here
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        });

        startLatch.await(); // Ensure worker picked it up

        // 2. Fill the Queue (Capacity 1)
        worker.newTask(() -> {}); 

        // 3. Try to add a 3rd task - Should fail immediately
        assertThrows(IllegalStateException.class, () -> {
            worker.newTask(() -> {});
        });

        // Release the worker to prevent teardown hang
        finishLatch.countDown();
    }

    @Test
    void testShutdown() throws InterruptedException {
        worker.shutdown();
        worker.join(2000);
        assertFalse(worker.isAlive());
    }

    // --- 4. Comparable Interface Tests ---

    @Test
    void testCompareTo_DifferentFatigue() throws InterruptedException {
        CountDownLatch l1 = new CountDownLatch(1);
        worker.newTask(l1::countDown);
        l1.await();
        Thread.sleep(20); // Wait for stats

        TiredThread lazyWorker = new TiredThread(2, 100.0); // Huge fatigue factor
        
        // lazyWorker has 0 fatigue (didn't work), worker has >0.
        // Lower fatigue comes first.
        assertTrue(lazyWorker.compareTo(worker) < 0);
        
        lazyWorker.shutdown();
    }

    // --- 5. Stability & Stress Tests ---

    @Test
    void testShutdownWhileIdle() {
        assertTimeoutPreemptively(java.time.Duration.ofMillis(1000), () -> {
            Thread.sleep(50);
            worker.shutdown();
            worker.join();
            assertFalse(worker.isAlive());
        });
    }
    
    @Test
    void testRapidLifecycle() {
        assertTimeoutPreemptively(java.time.Duration.ofSeconds(5), () -> {
            for(int i=0; i<50; i++) {
                TiredThread t = new TiredThread(i, 1.0);
                t.start();
                t.shutdown();
                t.join();
            }
        });
    }
   
    @Test
    void testComparableTransitivity() {
        TiredThread w1 = new TiredThread(1, 1.0);
        TiredThread w2 = new TiredThread(2, 1.0);
        TiredThread w3 = new TiredThread(3, 1.0);

        // All have 0 fatigue. Compare by ID: 1 < 2 < 3
        assertTrue(w1.compareTo(w2) < 0, "1 should be < 2");
        assertTrue(w2.compareTo(w3) < 0, "2 should be < 3");
        assertTrue(w1.compareTo(w3) < 0, "1 should be < 3 (Transitivity)");
    }

    @Test
    void testInterruptionTerminatesWorker() throws InterruptedException {
        Thread.sleep(50); 
        assertTrue(worker.isAlive());

        worker.interrupt();
        
        worker.join(1000);
        assertFalse(worker.isAlive(), "Worker should die if interrupted while waiting");
    }

    @Test
    void testCounterConsistencyStress() throws InterruptedException {
        int taskCount = 50;
        CountDownLatch latch = new CountDownLatch(taskCount);
        
        for (int i = 0; i < taskCount; i++) {
            final CountDownLatch taskFinished = new CountDownLatch(1);
            worker.newTask(() -> {
                taskFinished.countDown();
                latch.countDown();
            });
            taskFinished.await(); // Wait for slot to free up
        }

        latch.await();
        Thread.sleep(50); // Allow final updates
        
        assertTrue(worker.getTimeUsed() > 0);
        assertEquals(worker.getTimeUsed() * FATIGUE_FACTOR, worker.getFatigue(), 1e-9);
    }

    // --- 6. Edge Case Tests (ADDED BACK WITH FIX) ---

    @Test
    void testZeroFatigueFactor() throws InterruptedException {
        TiredThread superMan = new TiredThread(99, 0.0); // Factor 0
        superMan.start();

        CountDownLatch latch = new CountDownLatch(1);
        superMan.newTask(() -> {
            try { Thread.sleep(20); } catch (Exception e) {}
            latch.countDown();
        });

        latch.await();
        
        // FIX: Wait specifically here to ensure race condition is avoided
        Thread.sleep(50);
        
        assertTrue(superMan.getTimeUsed() > 0, "TimeUsed should still be recorded");
        assertEquals(0.0, superMan.getFatigue(), 0.0001, "Fatigue should be 0 for factor 0.0");
        
        superMan.shutdown();
        superMan.join();
    }
}