package com.example.moneytracker.api;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface CurrencyApiService {

    @GET("latest/{fromCurrency}")
    Call<ExchangeRateResponse> getLatestRates(
            @Path("fromCurrency") String fromCurrency
    );
}