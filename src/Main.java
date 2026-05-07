import java.util.Random;
import java.util.Scanner;

class NumberStorage {
    private final int[] numbers;
    private final int threadsAmount;

    private int bestValue = Integer.MAX_VALUE;
    private int bestIndex = -1;
    private int completedThreads = 0;

    public NumberStorage(int size, int threadsAmount) {
        this.threadsAmount = threadsAmount;
        this.numbers = new int[size];

        fillArray();
    }

    private void fillArray() {
        Random random = new Random();

        for (int i = 0; i < numbers.length; i++) {
            numbers[i] = random.nextInt(100000) + 1;
        }

        int negativeIndex = random.nextInt(numbers.length);
        int negativeValue = -(random.nextInt(900) + 100);

        numbers[negativeIndex] = negativeValue;

        System.out.println("У масив додано від’ємний елемент:");
        System.out.println("array[" + negativeIndex + "] = " + negativeValue);
        System.out.println();
    }

    public int getLength() {
        return numbers.length;
    }

    public int getValue(int index) {
        return numbers[index];
    }

    public int findMinIndexInRange(int start, int end) {
        int minIndex = start;

        for (int i = start + 1; i < end; i++) {
            if (numbers[i] < numbers[minIndex]) {
                minIndex = i;
            }
        }

        return minIndex;
    }

    public synchronized void updateGlobalMinimum(int value, int index) {
        if (value < bestValue) {
            bestValue = value;
            bestIndex = index;
        }
    }

    public synchronized void markThreadFinished() {
        completedThreads++;
        notify();
    }

    public synchronized void waitForAllThreads() {
        while (completedThreads < threadsAmount) {
            try {
                wait();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                System.out.println("Очікування потоків було перервано.");
                return;
            }
        }
    }

    public synchronized int getBestValue() {
        return bestValue;
    }

    public synchronized int getBestIndex() {
        return bestIndex;
    }
}

class MinSearchThread extends Thread {
    private final NumberStorage storage;
    private final int startIndex;
    private final int endIndex;

    public MinSearchThread(String name, NumberStorage storage, int startIndex, int endIndex) {
        super(name);
        this.storage = storage;
        this.startIndex = startIndex;
        this.endIndex = endIndex;
    }

    @Override
    public void run() {
        int localMinIndex = storage.findMinIndexInRange(startIndex, endIndex);
        int localMinValue = storage.getValue(localMinIndex);

        System.out.println(
                getName() +
                        ": індекси [" + startIndex + ".." + (endIndex - 1) + "]" +
                        ", локальний мінімум = " + localMinValue +
                        ", індекс = " + localMinIndex
        );

        storage.updateGlobalMinimum(localMinValue, localMinIndex);
        storage.markThreadFinished();
    }
}

public class Main {
    private static final int ARRAY_SIZE = 1_000_000;

    private static int readNumber(Scanner scanner, String text, int min, int max) {
        while (true) {
            System.out.print(text);

            if (scanner.hasNextInt()) {
                int value = scanner.nextInt();

                if (value >= min && value <= max) {
                    return value;
                }
            } else {
                scanner.next();
            }

            System.out.println("Помилка. Введіть число від " + min + " до " + max + ".");
        }
    }

    private static int findSequentialMinIndex(NumberStorage storage) {
        return storage.findMinIndexInRange(0, storage.getLength());
    }

    private static MinSearchThread[] createThreads(NumberStorage storage, int threadCount) {
        MinSearchThread[] threads = new MinSearchThread[threadCount];

        int basePartSize = storage.getLength() / threadCount;
        int extraElements = storage.getLength() % threadCount;

        int start = 0;

        for (int i = 0; i < threadCount; i++) {
            int currentPartSize = basePartSize;

            if (i < extraElements) {
                currentPartSize++;
            }

            int end = start + currentPartSize;

            threads[i] = new MinSearchThread(
                    "Потік-" + (i + 1),
                    storage,
                    start,
                    end
            );

            start = end;
        }

        return threads;
    }

    private static void startThreads(MinSearchThread[] threads) {
        for (MinSearchThread thread : threads) {
            thread.start();
        }
    }

    public static void main(String[] args) {
        Scanner scanner = new Scanner(System.in);

        System.out.println("Лабораторна робота №2");
        System.out.println("Тема: Засоби синхронізації потоків");
        System.out.println("Мова програмування: Java");
        System.out.println();

        int threadCount = readNumber(scanner, "Введіть кількість потоків: ", 1, 64);

        System.out.println();
        System.out.println("Розмір масиву: " + ARRAY_SIZE);
        System.out.println();

        NumberStorage storage = new NumberStorage(ARRAY_SIZE, threadCount);

        long sequentialStart = System.currentTimeMillis();
        int sequentialMinIndex = findSequentialMinIndex(storage);
        int sequentialMinValue = storage.getValue(sequentialMinIndex);
        long sequentialEnd = System.currentTimeMillis();

        System.out.println("--- Послідовний пошук ---");
        System.out.println("Мінімальний елемент = " + sequentialMinValue);
        System.out.println("Індекс мінімального елемента = " + sequentialMinIndex);
        System.out.println("Час виконання = " + (sequentialEnd - sequentialStart) + " мс");
        System.out.println();

        MinSearchThread[] threads = createThreads(storage, threadCount);

        long parallelStart = System.currentTimeMillis();

        startThreads(threads);
        storage.waitForAllThreads();

        long parallelEnd = System.currentTimeMillis();

        System.out.println();
        System.out.println("--- Паралельний пошук (" + threadCount + " потоків) ---");
        System.out.println("Мінімальний елемент = " + storage.getBestValue());
        System.out.println("Індекс мінімального елемента = " + storage.getBestIndex());
        System.out.println("Час виконання = " + (parallelEnd - parallelStart) + " мс");

        System.out.println();
        System.out.println("Роботу програми завершено.");

        scanner.close();
    }
}