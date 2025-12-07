package com.example.moneytracker.api;

import com.example.moneytracker.models.ExchangeRateResponse;
import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Path;

public interface ExchangeRateService {

    @GET("v4/latest/{base_currency}")
    Call<ExchangeRateResponse> getRates(@Path("base_currency") String baseCurrency);

}