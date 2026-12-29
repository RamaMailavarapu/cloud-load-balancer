package com.mycompany.javafxapplication1;

import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.SimpleStringProperty;

public class FileRecord {

    private SimpleIntegerProperty id;
    private SimpleStringProperty owner;
    private SimpleStringProperty filename;
    private SimpleStringProperty content;

    public FileRecord(int id, String owner, String filename, String content) {
        this.id = new SimpleIntegerProperty(id);
        this.owner = new SimpleStringProperty(owner);
        this.filename = new SimpleStringProperty(filename);
        this.content = new SimpleStringProperty(content != null ? content : "");
    }

    public int getId() {
        return id.get();
    }

    public SimpleIntegerProperty idProperty() {
        return id;
    }

    public String getOwner() {
        return owner.get();
    }

    public SimpleStringProperty ownerProperty() {
        return owner;
    }

    public String getFilename() {
        return filename.get();
    }

    public void setFilename(String name) {
        this.filename.set(name);
    }

    public SimpleStringProperty filenameProperty() {
        return filename;
    }

    public String getContent() {
        return content.get();
    }

    public void setContent(String text) {
        this.content.set(text);
    }

    public SimpleStringProperty contentProperty() {
        return content;
    }

    @Override
    public String toString() {
        return getFilename();
    }
}
