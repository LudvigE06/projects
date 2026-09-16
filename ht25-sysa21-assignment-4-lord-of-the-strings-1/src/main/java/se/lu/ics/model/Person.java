package se.lu.ics.model;

import java.util.ArrayList;

public class Person {
    private String id;
    private String name;
    private int age;

    private ArrayList<BankAccount> accounts = new ArrayList<BankAccount>();

    public Person(String name, int age) {
        this.name = name;
        this.age = age;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setAge(int age) {
        this.age = age;
    }

    public int getAge() {
        return age;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public void addAccount(BankAccount account) {
        if (accounts.size() >= 3) {
            return;
        }
        if (getAge() < 18) {
            return;
        }
        accounts.add(account);

    }

    public BankAccount findAccount(String accountNumber) {
        for (BankAccount account : accounts) {
            if (account.getAccountNumber().equals(accountNumber)) {
                return account;
            }
        }
        return null;
    }

    public double calculateTotalBalance() {
        double total = 0;
        for (BankAccount account : accounts) {
            total += account.getBalance();
        }
        return total;
    }

    public int getNumberOfAccounts() {
        return accounts.size();
    }

    public ArrayList<BankAccount> getAccounts() {
        return accounts;
    }

    @Override
    public String toString() {
        String idPart = (id == null) ? "(no-id)" : id;
        return idPart + " - " + name + " (" + age + " years)";
    }
}