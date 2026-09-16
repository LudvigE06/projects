package se.lu.ics.model;

public class BankAccount {
    private String accountNumber;
    private double balance;
    private int depositCount = 0;

    public BankAccount(String accountNumber) {
        this.accountNumber = accountNumber;
        this.balance = 0;
        this.depositCount = 0;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    public void setBalance(double balance) {
        this.balance = balance;
    }

    public String deposit(double amount) {
        if (amount <= 0){
            return "Amount must be greater than zero.";
        }

        depositCount++;
        balance += amount;

        if (depositCount % 10 == 0) {
            balance += amount * 0.01;
        }

        return ("Deposited: " + amount + ". New balance: " + balance);
    }

    public String withdraw(double amount) {
        if (amount <= 0) 
        {return "Amount must be greater than zero.";}
        if (amount > balance)  {
            return "Insufficient funds.";}

        balance -= amount;
        return ("Withdrew: " + amount + ". New balance: " + balance);
        }

    @Override
    public String toString() {
        return accountNumber + " (" + balance + ")";
    }
}
