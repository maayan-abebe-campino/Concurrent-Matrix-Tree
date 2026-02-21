/**
 * Represents a worker thread with a fatigue factor.
 * This class tracks the time spent on tasks and prioritizes idle time to reduce fatigue.
 *
 * <p>Invariants:
 * - The fatigue factor is constant for each thread.
 * - The thread processes one task at a time.
 *
 * <p>Implementation Details:
 * - Uses a single-slot blocking queue for task handoff.
 * - Tracks idle and busy times to calculate fatigue dynamically.
 */
package scheduling;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

public class TiredThread extends Thread implements Comparable<TiredThread> {

    private static final Runnable POISON_PILL = () -> {}; // Special task to signal shutdown

    private final int id; // Worker index assigned by the executor
    private final double fatigueFactor; // Multiplier for fatigue calculation

    private final AtomicBoolean alive = new AtomicBoolean(true); // Indicates if the worker should keep running

    // Single-slot handoff queue; executor will put tasks here
    private final BlockingQueue<Runnable> handoff = new ArrayBlockingQueue<>(1);

    private final AtomicBoolean busy = new AtomicBoolean(false); // Indicates if the worker is currently executing a task

    private final AtomicLong timeUsed = new AtomicLong(0); // Total time spent executing tasks
    private final AtomicLong timeIdle = new AtomicLong(0); // Total time spent idle
    private final AtomicLong idleStartTime = new AtomicLong(0); // Timestamp when the worker became idle

    public TiredThread(int id, double fatigueFactor) {
        this.id = id;
        this.fatigueFactor = fatigueFactor;
        this.idleStartTime.set(System.nanoTime());
        setName(String.format("FF=%.2f", fatigueFactor));
    }

    public int getWorkerId() {
        return id;
    }

    public double getFatigue() {
        return fatigueFactor * timeUsed.get();
    }

    public boolean isBusy() {
        return busy.get();
    }

    public long getTimeUsed() {
        return timeUsed.get();
    }

    public long getTimeIdle() {
        return timeIdle.get();
    }

    /**
     * Assign a task to this worker.
     * This method is non-blocking: if the worker is not ready to accept a task,
     * it throws IllegalStateException.
     */
    public void newTask(Runnable task) {
        if (!handoff.offer(task)) {
            throw new IllegalStateException("Worker " + id + " is not ready to accept a new task");
        }
    }

    /**
     * Request this worker to stop after finishing current task.
     * Inserts a poison pill so the worker wakes up and exits.
     */
    public void shutdown() {
        alive.set(false);
        try {
            handoff.put(POISON_PILL);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Override
    public void run() {
        while (alive.get()) {
            try {
                // Update idle time before waiting for task
                long waitStart = System.nanoTime();
                Runnable task = handoff.take(); // Wait for a task = "sleeping"
                long waitEnd = System.nanoTime();

                // Update idle time
                timeIdle.addAndGet(waitEnd - waitStart);
                
                // Check for poison pill
                if (task == POISON_PILL) {
                    break;
                }
                
                // Mark as busy and start timing
                busy.set(true);
                long taskStart = System.nanoTime();
                
                // Execute task
                task.run();
                
                // Update time used
                long taskEnd = System.nanoTime();
                timeUsed.addAndGet(taskEnd - taskStart);
                
                // Mark as idle again
                busy.set(false);
                idleStartTime.set(System.nanoTime());
                
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            }
        }
    }

    @Override
    public int compareTo(TiredThread o) {
        // Compare by fatigue level (lower is better)
        double thisFatigue = this.getFatigue();
        double otherFatigue = o.getFatigue();
        
        if (thisFatigue < otherFatigue) {
            return -1;
        } else if (thisFatigue > otherFatigue) {
            return 1;
        } else {
            return Integer.compare(this.id, o.id); // tie-breaker by ID
        }
    }
}