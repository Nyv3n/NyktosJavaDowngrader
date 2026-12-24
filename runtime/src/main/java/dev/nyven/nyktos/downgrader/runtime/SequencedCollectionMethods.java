package dev.nyven.nyktos.downgrader.runtime;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.LinkedHashSet;
import java.util.Iterator;
import java.util.List;
import java.util.NavigableSet;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.SortedSet;

/**
 * Replacements for {@code SequencedCollection} and {@code SequencedSet}.
 *
 * <p>On the target only {@link List}, {@link Deque}, {@link LinkedHashSet} and {@link SortedSet} have a
 * first and a last element.
 */
@Replaces({"java.util.SequencedCollection", "java.util.SequencedSet", "java.util.LinkedHashSet"})
@Difference("The last element of a LinkedHashSet is found by going through the whole set.")
public final class SequencedCollectionMethods {

    private SequencedCollectionMethods() {
    }

    public static <E> LinkedHashSet<E> newLinkedHashSet(int elements) {
        return new LinkedHashSet<>(HashMapMethods.capacity(elements));
    }

    public static <E> E getFirst(Collection<E> self) {
        if (self instanceof List) {
            return ListMethods.getFirst((List<E>) self);
        }
        return self instanceof Deque ? ((Deque<E>) self).getFirst() : self.iterator().next();
    }

    public static <E> E getLast(Collection<E> self) {
        if (self instanceof List) {
            return ListMethods.getLast((List<E>) self);
        }
        if (self instanceof Deque) {
            return ((Deque<E>) self).getLast();
        }
        if (self instanceof SortedSet) {
            return ((SortedSet<E>) self).last();
        }
        E last = null;
        if (self.isEmpty()) {
            throw new NoSuchElementException();
        }
        for (E element : self) {
            last = element;
        }
        return last;
    }

    public static <E> E removeFirst(Collection<E> self) {
        if (self instanceof List) {
            return ListMethods.removeFirst((List<E>) self);
        }
        if (self instanceof Deque) {
            return ((Deque<E>) self).removeFirst();
        }
        E element = getFirst(self);
        self.remove(element);
        return element;
    }

    public static <E> E removeLast(Collection<E> self) {
        if (self instanceof List) {
            return ListMethods.removeLast((List<E>) self);
        }
        if (self instanceof Deque) {
            return ((Deque<E>) self).removeLast();
        }
        if (self instanceof SortedSet) {
            E element = getLast(self);
            self.remove(element);
            return element;
        }
        Iterator<E> backwards = new ReversedIterator<>(self);
        E element = backwards.next();
        backwards.remove();
        return element;
    }

    public static <E> void addFirst(Collection<E> self, E element) {
        if (self instanceof List) {
            ((List<E>) self).add(0, element);
        } else if (self instanceof Deque) {
            ((Deque<E>) self).addFirst(element);
        } else if (self instanceof ReversedSet) {
            addLast(((ReversedSet<E>) self).original(), element);
        } else {
            checkLinked(self);
            self.remove(element);
            List<E> others = new ArrayList<>(self);
            self.clear();
            self.add(element);
            self.addAll(others);
        }
    }

    public static <E> void addLast(Collection<E> self, E element) {
        if (self instanceof List) {
            self.add(element);
        } else if (self instanceof Deque) {
            ((Deque<E>) self).addLast(element);
        } else if (self instanceof ReversedSet) {
            addFirst(((ReversedSet<E>) self).original(), element);
        } else {
            checkLinked(self);
            self.remove(element);
            self.add(element);
        }
    }

    public static <E> Collection<E> reversed(Collection<E> self) {
        if (self instanceof List) {
            return ListMethods.reversed((List<E>) self);
        }
        if (self instanceof Deque) {
            return DequeMethods.reversed((Deque<E>) self);
        }
        if (self instanceof NavigableSet) {
            return ((NavigableSet<E>) self).descendingSet();
        }
        if (self instanceof ReversedSet) {
            return ((ReversedSet<E>) self).original();
        }
        if (self instanceof ReversedValues) {
            return ((ReversedValues<E>) self).original();
        }
        return self instanceof Set ? new ReversedSet<>((Set<E>) self) : new ReversedValues<>(self);
    }

    private static void checkLinked(Collection<?> self) {
        if (!(self instanceof LinkedHashSet)) {
            throw new UnsupportedOperationException();
        }
    }
}
