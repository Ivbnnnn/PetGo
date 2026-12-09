package ru.mirea.petgo.android.analytics;

import java.util.List;
import java.util.Map;

public class AnalyticsSummary {

    private String from;
    private String to;

    private long total;
    private long active;
    private long archived;
    private long inPeriod;

    private Map<String, Long> byStatus;
    private Map<String, Long> byPriority;

    private Double avgPrice;
    private Double minPrice;
    private Double maxPrice;
    private Double revenueCompleted;
    private Double averageRating;

    private List<NameCount> topPets;
    private List<NameCount> topOwners;
    private List<NameCount> topWalkers;
    private List<NameCount> byDistrict;

    public String getFrom() {
        return from;
    }

    public String getTo() {
        return to;
    }

    public long getTotal() {
        return total;
    }

    public long getActive() {
        return active;
    }

    public long getArchived() {
        return archived;
    }

    public long getInPeriod() {
        return inPeriod;
    }

    public Map<String, Long> getByStatus() {
        return byStatus;
    }

    public Map<String, Long> getByPriority() {
        return byPriority;
    }

    public Double getAvgPrice() {
        return avgPrice;
    }

    public Double getMinPrice() {
        return minPrice;
    }

    public Double getMaxPrice() {
        return maxPrice;
    }

    public Double getRevenueCompleted() {
        return revenueCompleted;
    }

    public Double getAverageRating() {
        return averageRating;
    }

    public List<NameCount> getTopPets() {
        return topPets;
    }

    public List<NameCount> getTopOwners() {
        return topOwners;
    }

    public List<NameCount> getTopWalkers() {
        return topWalkers;
    }

    public List<NameCount> getByDistrict() {
        return byDistrict;
    }
}