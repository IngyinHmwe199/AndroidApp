package com.example.assignmentapp;

public class dataClass {
    private String Title;
    private String Description;
    private String Id;
    private String imageURL;
    private String Price;
    private boolean isMarked;
//    private String documentId; // Add this field

    public dataClass() {
        // No-arg constructor required for Firestore

    }

    public dataClass(String Title, String Description, String Id, String imageURL, String Price, boolean isMarked) {
        this.Title = Title;
        this.Description = Description;
        this.Id = Id;
        this.imageURL = imageURL;
        this.Price = Price;
        this.isMarked = isMarked;
    }

    public String getTitle() {
        return Title;
    }

    public void setTitle(String Title) {

        this.Title = Title;
    }
    //
    public String getId() {
        return Id;
    }

    public void setId(String Id) {

        this.Id = Id;
    }

    public String getDescription() {

        return Description;
    }

    public void setDescription(String Description) {

        this.Description = Description;
    }


    public String getPrice() {
        return Price;
    }

    public void setPrice(String price) {
        Price = price;
    }

    public String getImageURL() {
        return imageURL;
    }

    public void setImageURL(String imageURL) {
        this.imageURL = imageURL;
    }

    public boolean isMarked() {
        return isMarked;
    }

    public void setMarked(boolean marked) {
        isMarked = marked;
    }
}