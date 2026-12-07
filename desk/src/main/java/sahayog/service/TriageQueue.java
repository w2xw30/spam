package sahayog.service;

import sahayog.model.Incident;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.PriorityQueue;

/** Orders incidents so the most important one is always first. */
public class TriageQueue {

    /** Highest priority first; if equal, the older incident first. */
    public static final Comparator<Incident> BY_PRIORITY =
            Comparator.comparingInt(Incident::priorityScore).reversed()
                    .thenComparing(Incident::getCreatedAt);

    private final PriorityQueue<Incident> queue = new PriorityQueue<>(BY_PRIORITY);

    public void load(Collection<Incident> incidents) {
        queue.clear();
        queue.addAll(incidents);
    }

    public void add(Incident incident) {
        queue.add(incident);
    }

    public Incident peek() {
        return queue.peek();
    }

    public Incident poll() {
        return queue.poll();
    }

    public int size() {
        return queue.size();
    }

    /** A PriorityQueue is not sorted inside, so we copy it out in order for the table. */
    public List<Incident> inOrder() {
        PriorityQueue<Incident> copy = new PriorityQueue<>(queue);
        List<Incident> list = new ArrayList<>();
        while (!copy.isEmpty()) {
            list.add(copy.poll());
        }
        return list;
    }
}
