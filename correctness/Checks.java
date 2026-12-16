import java.util.*;

public class Checks {
    static void check(boolean test, String message) {
        if (!test) throw new AssertionError(message);
    }

    interface Store {
        void add(String x);
        String remove();
        String inspect();
        int size();
        default boolean isEmpty() { return size() == 0; }
        List<String> snapshot();
    }

    static final class StackArray implements Store {
        final String[] data;
        int topIndex = -1;
        StackArray(int cap) {
            if (cap <= 0) throw new IllegalArgumentException();
            data = new String[cap];
        }
        public int size() { return topIndex + 1; }
        public void add(String x) {
            if (size() == data.length) throw new IllegalStateException("FULL");
            data[++topIndex] = x;
        }
        public String inspect() {
            if (isEmpty()) throw new NoSuchElementException("EMPTY");
            return data[topIndex];
        }
        public String remove() {
            String x = inspect();
            data[topIndex--] = null;
            return x;
        }
        public List<String> snapshot() {
            return Arrays.asList(data).subList(0, size());
        }
    }

    static abstract class QueueArray implements Store {
        final String[] data;
        int n, front;
        long shifts;
        QueueArray(int cap) {
            if (cap <= 0) throw new IllegalArgumentException();
            data = new String[cap];
        }
        public int size() { return n; }
        public String inspect() {
            if (isEmpty()) throw new NoSuchElementException("EMPTY");
            return data[front];
        }
        public List<String> snapshot() {
            List<String> copy = new ArrayList<>();
            for (int i = 0; i < n; i++) copy.add(data[(front + i) % data.length]);
            return copy;
        }
    }

    static final class ShiftingQueue extends QueueArray {
        ShiftingQueue(int cap) { super(cap); }
        public void add(String x) {
            if (n == data.length) throw new IllegalStateException("FULL");
            data[n++] = x;
        }
        public String remove() {
            String x = inspect();
            for (int i = 1; i < n; i++) {
                data[i - 1] = data[i];
                shifts++;
            }
            data[--n] = null;
            return x;
        }
    }

    static final class RingQueue extends QueueArray {
        RingQueue(int cap) { super(cap); }
        public void add(String x) {
            if (n == data.length) throw new IllegalStateException("FULL");
            data[(front + n) % data.length] = x;
            n++;
        }
        public String remove() {
            String x = inspect();
            data[front] = null;
            front = (front + 1) % data.length;
            n--;
            return x;
        }
    }

    static void exhaustive(int kind) {
        int runs = 0, steps = 0, full = 0, empty = 0;
        for (int cap = 1; cap <= 3; cap++) {
            for (int word = 0; word < (1 << 12); word++) {
                Store test = switch (kind) {
                    case 0 -> new StackArray(cap);
                    case 1 -> new ShiftingQueue(cap);
                    default -> new RingQueue(cap);
                };
                List<String> model = new ArrayList<>();
                runs++;
                for (int i = 0; i < 6; i++) {
                    int action = (word >>> (2 * i)) & 3;
                    String x = action == 0 ? "A" : "B";
                    String expected = null, actual = null;
                    boolean expectFull = action < 2 && model.size() == cap;
                    boolean expectEmpty = action >= 2 && model.isEmpty();
                    if (!expectFull && !expectEmpty) {
                        int next = kind == 0 ? model.size() - 1 : 0;
                        if (action < 2) model.add(x);
                        else if (action == 2) expected = model.remove(next);
                        else expected = model.get(next);
                    }
                    try {
                        if (action < 2) test.add(x);
                        else actual = action == 2 ? test.remove() : test.inspect();
                        check(!expectFull && !expectEmpty, "missing exception");
                    } catch (NoSuchElementException e) {
                        check(expectEmpty && "EMPTY".equals(e.getMessage()), "wrong EMPTY");
                        empty++;
                    } catch (IllegalStateException e) {
                        check(expectFull && "FULL".equals(e.getMessage()), "wrong FULL");
                        full++;
                    }
                    check(Objects.equals(actual, expected), "return value");
                    check(model.size() == test.size(), "size");
                    check(model.isEmpty() == test.isEmpty(), "isEmpty");
                    check(model.equals(test.snapshot()), "contents");
                    steps++;
                }
            }
        }
        System.out.printf("%s: runs=%d steps=%d EMPTY=%d FULL=%d mismatches=0%n",
                List.of("Stack", "Shifting queue", "Ring queue").get(kind),
                runs, steps, empty, full);
    }

    static long drain(QueueArray q, int m, boolean alternating) {
        for (int i = 0; i < m; i++) {
            String x = Integer.toString(i);
            q.add(x);
            if (alternating) check(q.remove().equals(x), "alternating");
        }
        if (!alternating) {
            for (int i = 0; i < m; i++)
                check(q.remove().equals(Integer.toString(i)), "batch");
        }
        check(q.isEmpty(), "drain");
        return q.shifts;
    }

    static void workload(int m) {
        long a = drain(new ShiftingQueue(m), m, false);
        long b = drain(new RingQueue(m), m, false);
        long c = drain(new ShiftingQueue(m), m, true);
        long d = drain(new RingQueue(m), m, true);
        check(a == (long)m * (m - 1) / 2 && b == 0 && c == 0 && d == 0, "counts");
        System.out.printf("%5d %10d %10d %10d %10d%n", m, a, b, c, d);
    }

    static int moves;
    static void hanoi(int k, StackArray source, StackArray spare, StackArray target,
                      StackArray[] pegs) {
        if (k == 0) return;
        hanoi(k - 1, source, target, spare, pegs);
        check(!source.isEmpty() && target.size() < target.data.length, "move");
        check(target.isEmpty() || Integer.parseInt(source.inspect())
                < Integer.parseInt(target.inspect()), "illegal disk order");
        String disk = source.remove();
        target.add(disk);
        System.out.printf("%d disk=%s  A=%s  B=%s  C=%s%n", ++moves, disk,
                pegs[0].snapshot(), pegs[1].snapshot(), pegs[2].snapshot());
        hanoi(k - 1, spare, source, target, pegs);
    }

    static void bank(boolean fifo) {
        int[] arrival = {0, 1, 2, 5};
        int[] wait = new int[4];
        Store line = fifo ? new RingQueue(4) : new StackArray(4);
        String current = null;
        int finish = -1;
        StringBuilder order = new StringBuilder();
        System.out.println(fifo ? "Bank FIFO" : "Bank LIFO");
        for (int t = 0; t <= 16; t++) {
            boolean event = false;
            if (t == finish) {
                current = null;
                event = true;
            }
            for (int i = 0; i < arrival.length; i++) {
                if (t == arrival[i]) {
                    line.add("ABCD".substring(i, i+1));
                    event = true;
                }
            }
            if (current == null && !line.isEmpty()) {
                current = line.remove();
                finish = t + 4;
                order.append(current);
                int id = "ABCD".indexOf(current);
                wait[id] = t - arrival[id];
            }
            if (event) System.out.printf("%2d waiting=%s current=%s%n",
                    t, line.snapshot(), current == null ? "idle" : current);
        }
        check(current == null && line.isEmpty(), "bank did not drain");
        check(order.toString().equals(fifo ? "ABCD" : "ACDB"), "bank order");
        check(Arrays.equals(wait, fifo ? new int[]{0,3,6,7} : new int[]{0,11,2,3}), "wait");
        System.out.printf("order=%s waits(A,B,C,D)=%s mean=%.1f max=%d%n", order,
                Arrays.toString(wait), Arrays.stream(wait).average().orElseThrow(),
                Arrays.stream(wait).max().orElseThrow());
    }

    public static void main(String[] args) {
        Locale.setDefault(Locale.ROOT);
        for (int kind = 0; kind < 3; kind++) exhaustive(kind);
        System.out.println("    m      shift       ring  shift-alt   ring-alt");
        for (int m : new int[]{4, 16, 64, 256, 1024}) workload(m);
        RingQueue q = new RingQueue(5);
        for (String x : List.of("A", "B", "C", "D")) q.add(x);
        q.remove(); q.remove(); q.add("E"); q.add("F");
        check(q.snapshot().equals(List.of("C","D","E","F")), "wrap");
        System.out.printf("Wrap: storage=%s front=%d logical=%s%n",
                Arrays.toString(q.data), q.front, q.snapshot());
        StackArray[] pegs = {new StackArray(3), new StackArray(3), new StackArray(3)};
        for (String d : List.of("3","2","1")) pegs[0].add(d);
        System.out.println("Tower of Hanoi");
        hanoi(3, pegs[0], pegs[1], pegs[2], pegs);
        check(moves == 7 && pegs[2].snapshot().equals(List.of("3","2","1")), "Hanoi");
        bank(true);
        bank(false);
        System.out.println("All checks passed.");
    }
}
