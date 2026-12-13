package com.mariabekiarova.docsimilarity;

import java.io.PrintStream;

public final class Application {
    private Application() {}

    public static void main(String[] args) {
        printStatus(System.out);
    }

    static void printStatus(PrintStream output) {
        output.println("DocSimilarity Engine - build verification only");
    }
}
