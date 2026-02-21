/**
 * A thread pool executor that assigns tasks to the least fatigued worker.
 * This class ensures efficient task execution by prioritizing less busy threads.
 *
 * <p>Invariants:
 * - The idleMinHeap always contains non-busy workers.
 * - The inFlight counter accurately reflects the number of running tasks.
 *
 * <p>Implementation Details:
 * - Uses a priority queue to manage worker threads based on fatigue.
 * - Tasks are wrapped to ensure proper cleanup after execution.
 */
package scheduling;

import java.util.concurrent.PriorityBlockingQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Thread pool that assigns tasks to the least fatigued worker.
 * Fatigue = fatigueFactor * timeUsed
 * 
 * Invariants:
 * - Workers in idleMinHeap are not busy
 * - inFlight reflects number of running tasks
 * - Heap ordered by fatigue (min at top)
 */
public class TiredExecutor {

    private final TiredThread[] workers;
    private final PriorityBlockingQueue<TiredThread> idleMinHeap = new PriorityBlockingQueue<>();
    private final AtomicInteger inFlight = new AtomicInteger(0);
    private final Object completionLock = new Object(); // Lock for wait/notify for function submitAll

    public TiredExecutor(int numThreads) {
        workers = new TiredThread[numThreads];

        for (int i = 0; i < numThreads; i++) {
            double fatigueFactor = 0.5 + Math.random(); // random fatigue factor between 0.5 and 1.5
            workers[i] = new TiredThread(i, fatigueFactor);
            idleMinHeap.add(workers[i]);
            workers[i].start();
        }
    }

    public void submit(Runnable task) {
        try {
            // Get the least fatigued worker from the heap 
            TiredThread worker = idleMinHeap.take();
            
            // Increment in-flight counter
            inFlight.incrementAndGet();
            
            // Wrap the task to handle cleanup after execution
            Runnable wrappedTask = () -> {
                try {
                    task.run();
                } finally {
                    // Return worker to heap and decrement counter
                    int remaining = inFlight.decrementAndGet();
                    idleMinHeap.add(worker);
                    
                    // Notify waiting threads if all tasks completed for submitAll
                    if (remaining == 0) {
                        synchronized (completionLock) {
                            completionLock.notifyAll();
                        }
                    }
                }
            };
            
            // Assign the wrapped task to the worker
            worker.newTask(wrappedTask);
            
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("Interrupted while waiting for worker", e);
        }
    }

    public void submitAll(Iterable<Runnable> tasks) {
        // Submit all tasks
        for (Runnable task : tasks) {
            submit(task);
        }
        
        // Wait until all tasks finish using wait/notify
        synchronized (completionLock) {
            while (inFlight.get() > 0) {
                try {
                    completionLock.wait(); // Sleep until notified
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new RuntimeException("Interrupted while waiting for tasks to complete", e);
                }
            }
        }
    }

    public void shutdown() throws InterruptedException {
        
        //stop all workers
        for (TiredThread worker : workers) {
            worker.shutdown();
        }

        //wait for all workers to finish
        for (TiredThread worker : workers) {
            worker.join();
        }

    }

    public synchronized String getWorkerReport() {
        StringBuilder report = new StringBuilder();
        report.append("Worker Statistics:\n");
        report.append("==================\n");
        
        for (TiredThread worker : workers) {
            long timeUsed = worker.getTimeUsed();
            long timeIdle = worker.getTimeIdle();
            double fatigue = worker.getFatigue();
            int id = worker.getWorkerId();
            
            // Convert nanoseconds to milliseconds
            double timeUsedMs = timeUsed / 1_000_000.0;
            double timeIdleMs = timeIdle / 1_000_000.0;
            
            report.append("Worker " + id + ": TimeUsed=" + timeUsedMs + 
                         "ms, TimeIdle=" + timeIdleMs + 
                         "ms, Fatigue=" + fatigue + "\n");
        }
        
        return report.toString();
    }
}

