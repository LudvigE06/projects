package se.lu.ics.model;
import java.util.ArrayList;

public class personRegister {
    private ArrayList<Person> persons = new ArrayList<Person>();

    public void addPerson(Person person) {
        persons.add(person);
    }

    public Person findPerson(String id) {
        for (Person person : persons) {
            if (person.getId().equals(id)) {
                return person;
            }
        }
        return null;
    }

    public BankAccount findAccount(String accountNumber) {
        for (Person person : persons) {
            BankAccount account = person.findAccount(accountNumber);
            if (account != null) {
                return account;
            }
        }
        return null;

    }

    public double calculateTotalBalance() {
        double totalBalance = 0;

        for (Person p : persons) {
            totalBalance += p.calculateTotalBalance();
        }
        return totalBalance;

    }

    public void removePerson(Person person) {
        persons.remove(person);
    }

    public ArrayList<Person> getAllPersons() {
        return persons;
    }
}
