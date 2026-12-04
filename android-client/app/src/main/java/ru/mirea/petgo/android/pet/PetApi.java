package ru.mirea.petgo.android.pet;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Path;
import retrofit2.http.Query;

public interface PetApi {

    // GET /api/pets
    @GET("pets")
    Call<PetPage> getPets(
            @Query("page") int page,
            @Query("size") int size,
            @Query("sort") String sort
    );

    // GET /api/pets?ownerId=...
    @GET("pets")
    Call<PetPage> getPetsByOwner(
            @Query("ownerId") String ownerId,
            @Query("page") int page,
            @Query("size") int size
    );

    // GET /api/pets/{id}
    @GET("pets/{id}")
    Call<PetDto> getPet(
            @Path("id") String petId
    );

    // POST /api/pets
    @POST("pets")
    Call<PetDto> createPet(
            @Body PetWriteRequest request
    );

    // PUT /api/pets/{id}
    @PUT("pets/{id}")
    Call<PetDto> updatePet(
            @Path("id") String petId,
            @Body PetWriteRequest request
    );

    // DELETE /api/pets/{id}
    @DELETE("pets/{id}")
    Call<Void> deletePet(
            @Path("id") String petId
    );
}
