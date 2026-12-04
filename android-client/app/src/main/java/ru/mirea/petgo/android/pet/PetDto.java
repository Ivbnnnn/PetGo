package ru.mirea.petgo.android.pet;

import java.math.BigDecimal;

public class PetDto {

    private String id;
    private String name;
    private String ownerId;
    private String breed;
    private BigDecimal weight;
    private Integer age;
    private String specialNeeds;
    private String photoUrl;
    private String createdAt;

    public String getId() {
        return id;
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

    public String getCreatedAt() {
        return createdAt;
    }
}
