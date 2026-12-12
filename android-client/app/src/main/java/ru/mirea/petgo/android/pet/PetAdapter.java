package ru.mirea.petgo.android.pet;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import ru.mirea.petgo.android.R;

public class PetAdapter
        extends RecyclerView.Adapter<PetAdapter.PetViewHolder> {

    public interface OnPetClickListener {
        void onPetClick(PetDto pet);
    }

    private final List<PetDto> pets = new ArrayList<>();
    private final OnPetClickListener listener;

    public PetAdapter(OnPetClickListener listener) {
        this.listener = listener;
    }

    public void replacePets(List<PetDto> newPets) {
        pets.clear();

        if (newPets != null) {
            pets.addAll(newPets);
        }

        notifyDataSetChanged();
    }

    public void appendPets(List<PetDto> additionalPets) {
        if (additionalPets == null || additionalPets.isEmpty()) {
            return;
        }

        int startPosition = pets.size();

        pets.addAll(additionalPets);

        notifyItemRangeInserted(
                startPosition,
                additionalPets.size()
        );
    }

    public void clear() {
        pets.clear();
        notifyDataSetChanged();
    }

    public int getPetCount() {
        return pets.size();
    }

    @NonNull
    @Override
    public PetViewHolder onCreateViewHolder(
            @NonNull ViewGroup parent,
            int viewType
    ) {
        View view = LayoutInflater
                .from(parent.getContext())
                .inflate(
                        R.layout.item_pet,
                        parent,
                        false
                );

        return new PetViewHolder(view);
    }

    @Override
    public void onBindViewHolder(
            @NonNull PetViewHolder holder,
            int position
    ) {
        PetDto pet = pets.get(position);

        holder.name.setText(
                pet.getName() == null || pet.getName().codePoints().allMatch(Character::isWhitespace)
                        ? "Без имени"
                        : pet.getName()
        );

        List<String> details = new ArrayList<>();

        if (pet.getBreed() != null
                && !pet.getBreed().codePoints().allMatch(Character::isWhitespace)) {
            details.add(pet.getBreed());
        }

        if (pet.getAge() != null) {
            details.add(pet.getAge() + " лет");
        }

        if (pet.getWeight() != null) {
            details.add(
                    pet.getWeight()
                            .stripTrailingZeros()
                            .toPlainString() + " кг"
            );
        }

        holder.info.setText(
                details.isEmpty()
                        ? "Информация не указана"
                        : String.join(" · ", details)
        );

        String needs = pet.getSpecialNeeds();

        holder.needs.setText(
                needs == null || needs.codePoints().allMatch(Character::isWhitespace)
                        ? "Без особых потребностей"
                        : needs
        );

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onPetClick(pet);
            }
        });
    }

    @Override
    public int getItemCount() {
        return pets.size();
    }

    static class PetViewHolder extends RecyclerView.ViewHolder {

        TextView name;
        TextView info;
        TextView needs;

        PetViewHolder(@NonNull View itemView) {
            super(itemView);

            name = itemView.findViewById(R.id.petName);
            info = itemView.findViewById(R.id.petInfo);
            needs = itemView.findViewById(R.id.petNeeds);
        }
    }
}
