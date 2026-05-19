package com.bank.izbank.database;

import android.app.Application;

import com.parse.Parse;

public class ParseStarterClass extends Application {

    @Override
    public void onCreate() {
        super.onCreate();

        Parse.initialize(new Parse.Configuration.Builder(this)
                .applicationId("oe0jEOQHVUZEgn8xA6Z1Nz6UB4Axf4DxhCywcVsT")
                .clientKey("tzYGcJwoTaZy6isgyb9ETAPHR9kdn9q8MyLigjCy")
                .server("https://parseapi.back4app.com/")
                .build()
        );

    }
}
