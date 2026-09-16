package se.lu.ics;

// Använd kommando för att köra Test: java -cp "target/classes:target/test-classes" se.lu.ics.Test

import se.lu.ics.model.BankAccount;
import se.lu.ics.model.Person;
import se.lu.ics.model.personRegister;

public class Test {
    public static void main(String[] args) {
        personRegister registerTest = new personRegister();

        Person person1 = new Person("Isak", 24);
        Person person2 = new Person("Namn", 99);

        person1.setId("P1");
        person2.setId("P2");

        registerTest.addPerson(person1);
        registerTest.addPerson(person2);

        BankAccount account1 = new BankAccount("ABC101");
        BankAccount account2 = new BankAccount("ABC123");
        BankAccount account3 = new BankAccount("UNI123");
        BankAccount account4 = new BankAccount("HEJ321");

        person1.addAccount(account1);
        person1.addAccount(account2);
        person2.addAccount(account3);
        person2.addAccount(account4);

        System.out.println("Total balance for Isak " + person1.calculateTotalBalance());
        System.out.println("Total balance in the register: " + registerTest.calculateTotalBalance());

        BankAccount found = registerTest.findAccount("ABC101");
        System.out.println("Finding account ABC101" + (found != null ? found.getAccountNumber() : "not found"));

        System.out.println("\nTesting business rules...");

        // Rule 1: A person must not have more than 3 accounts
        person1.addAccount(new BankAccount("ABC103"));
        person1.addAccount(new BankAccount("ABC104"));

        if (person1.getNumberOfAccounts() == 3) {
            System.out.println("Rule 1 PASSED");
        } else {
            System.out.println("Rule 1 FAILED");
        }

        // Rule 2: Cannot withdraw to negative balance
        account1.deposit(500);
        double beforeWithdraw = account1.getBalance();
        account1.withdraw(beforeWithdraw + 1);
        double afterWithdraw = account1.getBalance();

        if (afterWithdraw == beforeWithdraw) {
            System.out.println("Rule 2 PASSED");
        } else {
            System.out.println("Rule 2 FAILED");
        }

        // Rule 3: Person must be 18
        Person under = new Person("Under", 15);
        under.setId("UNDER");
        registerTest.addPerson(under);

        BankAccount underAcc = new BankAccount("UNDER1");
        under.addAccount(underAcc);

        if (under.getNumberOfAccounts() == 0) {
            System.out.println("Rule 3 PASSED");
        } else {
            System.out.println("Rule 3 FAILED");
        }

        // Rule 4: 10th deposit gives 1% bonus
        BankAccount bonusTest = new BankAccount("Bonus99");
        person2.addAccount(bonusTest);

        for (int i = 1; i <= 10; i++) {
            bonusTest.deposit(1000);
            if (i == 10) {
                System.out.println("\n10th deposit done. Expected balance: 10010.0");
            }
        }

        System.out.println("Balance after 10 deposits: " + bonusTest.getBalance());

        if (bonusTest.getBalance() == 10010.0) {
            System.out.println("Rule 4 PASSED");
        } else {
            System.out.println("Rule 4 FAILED");
        }

        System.out.println("\nTest done");
    }
}
