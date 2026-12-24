package dev.nyven.nyktos.downgrader.runtime;

import java.util.AbstractCollection;
import java.util.Deque;
import java.util.Iterator;

/** A view of a deque in reverse order. Changes go to the original. */
final class ReversedDeque<E> extends AbstractCollection<E> implements Deque<E>, ReversedCollection {

    private final Deque<E> original;

    ReversedDeque(Deque<E> original) {
        this.original = original;
    }

    Deque<E> original() {
        return original;
    }

    @Override
    public Iterator<E> iterator() {
        return original.descendingIterator();
    }

    @Override
    public Iterator<E> descendingIterator() {
        return original.iterator();
    }

    @Override
    public int size() {
        return original.size();
    }

    @Override
    public boolean contains(Object o) {
        return original.contains(o);
    }

    @Override
    public void clear() {
        original.clear();
    }

    @Override
    public boolean add(E e) {
        original.addFirst(e);
        return true;
    }

    @Override
    public void addFirst(E e) {
        original.addLast(e);
    }

    @Override
    public void addLast(E e) {
        original.addFirst(e);
    }

    @Override
    public boolean offer(E e) {
        return original.offerFirst(e);
    }

    @Override
    public boolean offerFirst(E e) {
        return original.offerLast(e);
    }

    @Override
    public boolean offerLast(E e) {
        return original.offerFirst(e);
    }

    @Override
    public void push(E e) {
        original.addLast(e);
    }

    @Override
    public E remove() {
        return original.removeLast();
    }

    @Override
    public E removeFirst() {
        return original.removeLast();
    }

    @Override
    public E removeLast() {
        return original.removeFirst();
    }

    @Override
    public E pop() {
        return original.removeLast();
    }

    @Override
    public E poll() {
        return original.pollLast();
    }

    @Override
    public E pollFirst() {
        return original.pollLast();
    }

    @Override
    public E pollLast() {
        return original.pollFirst();
    }

    @Override
    public E element() {
        return original.getLast();
    }

    @Override
    public E getFirst() {
        return original.getLast();
    }

    @Override
    public E getLast() {
        return original.getFirst();
    }

    @Override
    public E peek() {
        return original.peekLast();
    }

    @Override
    public E peekFirst() {
        return original.peekLast();
    }

    @Override
    public E peekLast() {
        return original.peekFirst();
    }

    @Override
    public boolean remove(Object o) {
        return original.removeLastOccurrence(o);
    }

    @Override
    public boolean removeFirstOccurrence(Object o) {
        return original.removeLastOccurrence(o);
    }

    @Override
    public boolean removeLastOccurrence(Object o) {
        return original.removeFirstOccurrence(o);
    }
}
