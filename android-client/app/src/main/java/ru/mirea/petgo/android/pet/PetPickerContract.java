package ru.mirea.petgo.android.pet;

import android.content.Context;
import android.content.Intent;

public final class PetPickerContract {

    public static final String EXTRA_PICK_MODE =
            "ru.mirea.petgo.PICK_PET";

    public static final String EXTRA_OWNER_ID =
            "ru.mirea.petgo.OWNER_ID";

    public static final String EXTRA_SELECTED_PET_ID =
            "ru.mirea.petgo.SELECTED_PET_ID";

    public static final String EXTRA_SELECTED_PET_NAME =
            "ru.mirea.petgo.SELECTED_PET_NAME";

    private PetPickerContract() {
    }

    public static Intent createIntent(
            Context context,
            String ownerId
    ) {
        if (ownerId == null || ownerId.trim().isEmpty()) {
            throw new IllegalArgumentException(
                    "Для выбора своего питомца нужен ID владельца"
            );
        }

        Intent intent = new Intent(
                context,
                PetListActivity.class
        );

        intent.putExtra(EXTRA_PICK_MODE, true);
        intent.putExtra(EXTRA_OWNER_ID, ownerId);

        return intent;
    }

    public static String getSelectedPetId(
            Intent data
    ) {
        return data == null
                ? null
                : data.getStringExtra(
                        EXTRA_SELECTED_PET_ID
                );
    }

    public static String getSelectedPetName(
            Intent data
    ) {
        return data == null
                ? null
                : data.getStringExtra(
                        EXTRA_SELECTED_PET_NAME
                );
    }
}
