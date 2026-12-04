package ru.mirea.petgo.android.pet;

import java.math.BigDecimal;

public class PetWriteRequest {

    private final String name;
    private final String ownerId;
    private final String breed;
    private final BigDecimal weight;
    private final Integer age;
    private final String specialNeeds;
    private final String photoUrl;

    public PetWriteRequest(
            String name,
            String ownerId,
            String breed,
            BigDecimal weight,
            Integer age,
            String specialNeeds,
            String photoUrl
    ) {
        this.name = name;
        this.ownerId = ownerId;
        this.breed = breed;
        this.weight = weight;
        this.age = age;
        this.specialNeeds = specialNeeds;
        this.photoUrl = photoUrl;
    }

    public String getName() {
        return name;
    }

    public String getOwnerId() {
        return ownerId;
    }

    public String getBreed() {
        return breed;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public Integer getAge() {
        return age;
    }

    public String getSpecialNeeds() {
        return specialNeeds;
    }

    public String getPhotoUrl() {
        return photoUrl;
    }
}
