package scheduling;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

public class TiredExecutorTest {

    private TiredExecutor executor;

    @BeforeEach
    void setUp() {
        executor = new TiredExecutor(3); // 3 workers
    }

    @AfterEach
    void tearDown() throws InterruptedException {
        if (executor != null) {
            executor.shutdown();
        }
    }

    @Test
    void testSubmitSingleTask() throws InterruptedException {
        AtomicInteger counter = new AtomicInteger(0);
        
        executor.submit(() -> {
            counter.incrementAndGet();
        });
        
        Thread.sleep(100); // Give time for task to complete
        assertEquals(1, counter.get(), "Task should have executed once");
    }

    @Test
    void testSubmitMultipleTasks() throws InterruptedException {
        AtomicInteger counter = new AtomicInteger(0);
        
        for (int i = 0; i < 10; i++) {
            executor.submit(() -> {
                counter.incrementAndGet();
            });
        }
        
        Thread.sleep(200); // Give time for all tasks to complete
        assertEquals(10, counter.get(), "All 10 tasks should have executed");
    }

    @Test
    void testSubmitAll() {
        AtomicInteger counter = new AtomicInteger(0);
        List<Runnable> tasks = new ArrayList<>();
        
        for (int i = 0; i < 5; i++) {
            tasks.add(() -> {
                counter.incrementAndGet();
                try {
                    Thread.sleep(50); // Simulate work
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        
        executor.submitAll(tasks);
        
        // submitAll should wait for all tasks to complete
        assertEquals(5, counter.get(), "All 5 tasks should have completed");
    }

    @Test
    void testSubmitAllWaitsForCompletion() {
        AtomicInteger counter = new AtomicInteger(0);
        List<Runnable> tasks = new ArrayList<>();
        
        for (int i = 0; i < 3; i++) {
            tasks.add(() -> {
                try {
                    Thread.sleep(100);
                    counter.incrementAndGet();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        
        long start = System.currentTimeMillis();
        executor.submitAll(tasks);
        long elapsed = System.currentTimeMillis() - start;
        
        assertEquals(3, counter.get(), "All tasks should be done");
        assertTrue(elapsed >= 100, "submitAll should have waited for tasks");
    }

    @Test
    void testWorkerDistribution() {
        AtomicInteger counter = new AtomicInteger(0);
        List<Runnable> tasks = new ArrayList<>();
        
        // Create more tasks than workers
        for (int i = 0; i < 9; i++) {
            tasks.add(() -> {
                counter.incrementAndGet();
                try {
                    Thread.sleep(50);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        
        executor.submitAll(tasks);
        assertEquals(9, counter.get(), "All tasks should complete");
    }

    @Test
    void testGetWorkerReport() throws InterruptedException {
        // Submit some tasks
        for (int i = 0; i < 5; i++) {
            executor.submit(() -> {
                try {
                    Thread.sleep(10);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        
        Thread.sleep(200); // Wait for tasks to complete
        
        String report = executor.getWorkerReport();
        assertNotNull(report, "Report should not be null");
        assertTrue(report.contains("Worker Statistics"), "Report should contain header");
        assertTrue(report.contains("Worker 0"), "Report should contain worker 0");
        assertTrue(report.contains("TimeUsed"), "Report should contain TimeUsed");
        assertTrue(report.contains("TimeIdle"), "Report should contain TimeIdle");
        assertTrue(report.contains("Fatigue"), "Report should contain Fatigue");
    }

    @Test
    void testShutdown() throws InterruptedException {
        AtomicInteger counter = new AtomicInteger(0);
        
        executor.submit(() -> {
            counter.incrementAndGet();
        });
        
        Thread.sleep(100);
        executor.shutdown();
        
        // After shutdown, all workers should be stopped
        assertEquals(1, counter.get());
    }

    @Test
    void testFatigueDistribution() {
        List<Runnable> tasks = new ArrayList<>();
        
        // Create tasks with varying workloads
        for (int i = 0; i < 12; i++) {
            int sleepTime = (i % 3 + 1) * 10; // 10, 20, or 30 ms
            tasks.add(() -> {
                try {
                    Thread.sleep(sleepTime);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        
        executor.submitAll(tasks);
        
        String report = executor.getWorkerReport();
        assertNotNull(report);
        
        // All workers should have some fatigue
        assertTrue(report.contains("Worker 0"));
        assertTrue(report.contains("Worker 1"));
        assertTrue(report.contains("Worker 2"));
    }

    @Test
    void testEmptySubmitAll() {
        List<Runnable> emptyTasks = new ArrayList<>();
        
        // Should complete immediately without errors
        assertDoesNotThrow(() -> executor.submitAll(emptyTasks));
    }

    // ---------------------------------------------------------
    //    EDGE CASES TESTS: Robustness and Stress
    // ---------------------------------------------------------

    /**
     * Error Handling Test:
     * Verifies that if a task throws an exception, the executor's internal counter
     * is still decremented correctly and 'submitAll' does not hang (deadlock).
     */
    @Test
    void testTaskExceptionDoesNotBlockExecution() {
        List<Runnable> tasks = new ArrayList<>();
        AtomicInteger successCounter = new AtomicInteger(0);

        // Task 1: Throws an exception
        tasks.add(() -> {
            throw new RuntimeException("Calculation failed!");
        });

        // Task 2: Valid task
        tasks.add(() -> successCounter.incrementAndGet());

        // This should not hang indefinitely despite the exception in Task 1
        assertDoesNotThrow(() -> executor.submitAll(tasks));

        // Ensure the valid task still finished
        assertEquals(1, successCounter.get(), "The valid task should have completed despite the neighbor's failure");
    }

    /**
     * Stress Test (Large Matrices Equivalent):
     * Simulates processing a very large matrix by submitting a high volume of small tasks.
     * Checks for race conditions and dropped tasks.
     */
    @Test
    void testHighLoadProcessing_1000Tasks() {
        int taskCount = 1000;
        AtomicInteger counter = new AtomicInteger(0);
        List<Runnable> tasks = new ArrayList<>(taskCount);

        for (int i = 0; i < taskCount; i++) {
            tasks.add(counter::incrementAndGet);
        }

        executor.submitAll(tasks);

        assertEquals(taskCount, counter.get(), "All 1000 tasks should have been processed successfully");
    }

    /**
     * Concurrency Test:
     * Verifies that the TiredExecutor is thread-safe itself.
     * Multiple external threads submit tasks to the executor simultaneously.
     */
    @Test
    void testConcurrentSubmissionsFromMultipleThreads() throws InterruptedException {
        int numberOfSubmitters = 5;
        int tasksPerSubmitter = 100;
        AtomicInteger totalProcessed = new AtomicInteger(0);
        
        Thread[] submitters = new Thread[numberOfSubmitters];
        TiredExecutor sharedExecutor = executor; // Use the setup executor

        for (int i = 0; i < numberOfSubmitters; i++) {
            submitters[i] = new Thread(() -> {
                List<Runnable> batch = new ArrayList<>();
                for (int j = 0; j < tasksPerSubmitter; j++) {
                    batch.add(totalProcessed::incrementAndGet);
                }
                sharedExecutor.submitAll(batch);
            });
            submitters[i].start();
        }

        // Wait for all submitter threads to finish
        for (Thread t : submitters) {
            t.join();
        }

        assertEquals(numberOfSubmitters * tasksPerSubmitter, totalProcessed.get(), 
            "All tasks from concurrent submitters should be processed");
    }

    /**
     * Edge Case: Single Thread Execution.
     * Verifies logic holds when pool size is 1 (essentially serial execution).
     */
    @Test
    void testSingleThreadExecutor_SerialBehavior() throws InterruptedException {
        // Setup a local executor with only 1 worker
        TiredExecutor singleThreadExecutor = new TiredExecutor(1);
        AtomicInteger counter = new AtomicInteger(0);
        
        List<Runnable> tasks = new ArrayList<>();
        for(int i=0; i<5; i++) {
            final int order = i;
            tasks.add(() -> {
                // Should execute roughly in order if tasks are quick, 
                // but main check is that they all finish.
                counter.incrementAndGet();
            });
        }

        singleThreadExecutor.submitAll(tasks);
        singleThreadExecutor.shutdown();

        assertEquals(5, counter.get());
    }
}
