package ru.mirea.petgo.android.walkrequest;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import ru.mirea.petgo.android.network.ApiClient;
import ru.mirea.petgo.android.pet.PetApi;

final class PetNames {
    private final WalkActivity activity;
    private final PetApi pets = ApiClient.create(PetApi.class);
    private final Map<String, String> names = new HashMap<>();
    private final Set<String> requested = new HashSet<>();

    PetNames(WalkActivity activity) {
        this.activity = activity;
    }

    String name(String id) {
        return WalkActivity.text(names.getOrDefault(id, id));
    }

    void load(String id, Runnable onLoaded) {
        if (id == null || !requested.add(id)) return;
        activity.request(pets.getPet(id), pet -> {
            if (pet != null && pet.getName() != null) {
                names.put(id, pet.getName());
                onLoaded.run();
            }
        }, code -> {
            if (code == 0 || code >= 500) requested.remove(id);
        });
    }
}
