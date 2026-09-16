package se.lu.ics.model;

public class AppModel {
    private personRegister personRegister;

    public AppModel() {
        this.personRegister = new personRegister();
    }

    public personRegister getpersonrRegister() {
        return this.personRegister;
    }
}