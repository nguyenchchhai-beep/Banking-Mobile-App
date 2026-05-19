package com.bank.izbank.Bill;

import java.io.Serializable;
import java.util.Date;

public class GasBill extends Bill implements Serializable {
    private static final String type = "Gas Bill";
    private int amount;
    private Date date;

    public GasBill(int amount, Date date) {
        this.amount = amount;
        this.date = date;
    }

    public GasBill() {
        this.date = new Date();
        this.amount = 0;
    }

    public GasBill(int amount) {
        this.amount = amount;
        this.date = new Date();
    }

    @Override
    public String getType() {
        return type;
    }

    @Override
    public int getAmount() {
        return amount;
    }

    @Override
    public void setAmount(int amount) {
        this.amount = amount;
    }

    @Override
    public Date getDate() {
        return date;
    }

    @Override
    public void setDate(Date date) {
        this.date = date;
    }
}
