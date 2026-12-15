package com.pedalog.api.ride;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.pedalog.api.bike.Bike;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** One ride. Units: kilometres, whole minutes of moving time, metres of climbing (spec 9.2). */
@Entity
@Table(name = "rides")
public class Ride {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // "date" is a reserved word in SQL, so the column gets another name.
    @Column(name = "ride_date", nullable = false)
    private LocalDate date;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal distanceKm;

    @Column(nullable = false)
    private int movingTimeMinutes;

    @Column(nullable = false)
    private int elevationGainM;

    @Column(length = 1000)
    private String notes;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bike_id", nullable = false)
    private Bike bike;

    /** For JPA only. */
    protected Ride() {
    }

    public Ride(LocalDate date, BigDecimal distanceKm, int movingTimeMinutes, int elevationGainM, String notes,
            Bike bike) {
        this.date = date;
        this.distanceKm = distanceKm;
        this.movingTimeMinutes = movingTimeMinutes;
        this.elevationGainM = elevationGainM;
        this.notes = notes;
        this.bike = bike;
    }

    public Long getId() {
        return id;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public BigDecimal getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(BigDecimal distanceKm) {
        this.distanceKm = distanceKm;
    }

    public int getMovingTimeMinutes() {
        return movingTimeMinutes;
    }

    public void setMovingTimeMinutes(int movingTimeMinutes) {
        this.movingTimeMinutes = movingTimeMinutes;
    }

    public int getElevationGainM() {
        return elevationGainM;
    }

    public void setElevationGainM(int elevationGainM) {
        this.elevationGainM = elevationGainM;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Bike getBike() {
        return bike;
    }

    public void setBike(Bike bike) {
        this.bike = bike;
    }
}
