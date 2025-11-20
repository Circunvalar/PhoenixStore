package com.ucentral.edu.desarrollos.proyectophoenixstore.configuracion;

import com.mercadopago.client.preference.PreferenceClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class MercadoPagoConfiguracion {


    @Value("${mercadopago.access-token}")
    private String accessToken;

    @Bean
    public PreferenceClient preferenceClient() {
        com.mercadopago.MercadoPagoConfig.setAccessToken(accessToken);
        return new PreferenceClient();
    }
}
