package quizapp;

import java.util.List;

public final class QuestionBank {
    private QuestionBank() {
    }

    public static List<Question> getQuestions() {
        return List.of(
                new Question(
                        "Which language is primarily used for Android app development?",
                        List.of("Python", "Java", "C", "Swift"),
                        2,
                        "Java Basics",
                        "Easy",
                        "Java was the primary language for Android app development for many years before Kotlin became popular."
                ),
                new Question(
                        "What does JVM stand for?",
                        List.of("Java Variable Method", "Joint Virtual Machine", "Java Virtual Machine", "Java Verified Mode"),
                        3,
                        "Java Basics",
                        "Easy",
                        "The JVM runs Java bytecode and makes Java programs portable across platforms."
                ),
                new Question(
                        "Which keyword is used to inherit a class in Java?",
                        List.of("implements", "extends", "inherits", "super"),
                        2,
                        "OOP",
                        "Easy",
                        "A class uses extends to inherit from another class in Java."
                ),
                new Question(
                        "Which method is the entry point of a Java program?",
                        List.of("run()", "start()", "main()", "init()"),
                        3,
                        "Java Basics",
                        "Easy",
                        "Execution begins in the main() method when the JVM starts an application."
                ),
                new Question(
                        "Which collection stores unique elements only?",
                        List.of("List", "ArrayList", "Set", "Vector"),
                        3,
                        "Collections",
                        "Easy",
                        "Set implementations do not allow duplicate elements."
                ),
                new Question(
                        "Which exception is checked at compile time?",
                        List.of("NullPointerException", "ArithmeticException", "IOException", "ArrayIndexOutOfBoundsException"),
                        3,
                        "Exception Handling",
                        "Medium",
                        "IOException is a checked exception and must be handled or declared."
                ),
                new Question(
                        "Which interface is implemented by ArrayList?",
                        List.of("Set", "Queue", "List", "Map"),
                        3,
                        "Collections",
                        "Easy",
                        "ArrayList is a resizable-array implementation of the List interface."
                ),
                new Question(
                        "What is the size of an int in Java?",
                        List.of("8 bits", "16 bits", "32 bits", "64 bits"),
                        3,
                        "Java Basics",
                        "Easy",
                        "An int is always 32 bits in Java regardless of platform."
                ),
                new Question(
                        "Which keyword prevents a method from being overridden?",
                        List.of("static", "final", "private", "const"),
                        2,
                        "OOP",
                        "Medium",
                        "A final method can be inherited but cannot be overridden in subclasses."
                ),
                new Question(
                        "Which stream is commonly used to read text from the console?",
                        List.of("Scanner", "FileReader", "BufferedOutputStream", "PrintWriter"),
                        1,
                        "Input Output",
                        "Easy",
                        "Scanner is a simple and common choice for reading console input."
                ),
                new Question(
                        "What does the super keyword refer to?",
                        List.of("The current object", "The parent class object", "A static method", "The interface implementation"),
                        2,
                        "OOP",
                        "Medium",
                        "super is used to access members of the immediate parent class."
                ),
                new Question(
                        "Which package contains ArrayList?",
                        List.of("java.io", "java.lang", "java.sql", "java.util"),
                        4,
                        "Collections",
                        "Easy",
                        "Most core collection classes are available in java.util."
                ),
                new Question(
                        "What is method overloading?",
                        List.of("Using one method in many classes", "Creating methods with the same name but different parameters", "Changing a method in a subclass", "Hiding a variable in another class"),
                        2,
                        "OOP",
                        "Medium",
                        "Overloading means multiple methods share a name but differ by parameter list."
                ),
                new Question(
                        "Which Java feature enables code reuse through inheritance, abstraction, encapsulation, and polymorphism?",
                        List.of("JDBC", "OOP", "JVM", "JRE"),
                        2,
                        "OOP",
                        "Easy",
                        "OOP is the programming paradigm that includes these four core principles."
                ),
                new Question(
                        "Which loop is guaranteed to execute at least once?",
                        List.of("for", "while", "enhanced for", "do-while"),
                        4,
                        "Control Flow",
                        "Easy",
                        "A do-while loop checks the condition after the loop body runs once."
                ),
                new Question(
                        "Which keyword is used to handle exceptions?",
                        List.of("catch", "throws", "final", "import"),
                        1,
                        "Exception Handling",
                        "Easy",
                        "catch is used to handle exceptions thrown in a try block."
                ),
                new Question(
                        "What is the default value of a boolean instance variable?",
                        List.of("true", "false", "null", "0"),
                        2,
                        "Java Basics",
                        "Medium",
                        "boolean fields default to false when no value is assigned."
                ),
                new Question(
                        "Which interface is used for sorting custom objects naturally?",
                        List.of("Runnable", "Serializable", "Comparable", "Cloneable"),
                        3,
                        "Advanced Java",
                        "Medium",
                        "Comparable provides the compareTo method for natural ordering."
                ),
                new Question(
                        "Which annotation marks a method that overrides a superclass method?",
                        List.of("@Inherited", "@Override", "@Deprecated", "@SuppressWarnings"),
                        2,
                        "Advanced Java",
                        "Easy",
                        "@Override tells the compiler that a method is intended to override a parent method."
                )
        );
    }
}
