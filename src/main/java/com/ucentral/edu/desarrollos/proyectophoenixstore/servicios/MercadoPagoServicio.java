package com.ucentral.edu.desarrollos.proyectophoenixstore.servicios;

import com.mercadopago.client.preference.PreferenceBackUrlsRequest;
import com.mercadopago.client.preference.PreferenceClient;
import com.mercadopago.client.preference.PreferenceItemRequest;
import com.mercadopago.client.preference.PreferenceRequest;
import com.mercadopago.exceptions.MPApiException;
import com.mercadopago.exceptions.MPException;
import com.mercadopago.resources.preference.Preference;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;

@Service
public class MercadoPagoServicio {

    private static final Logger log = LoggerFactory.getLogger(MercadoPagoServicio.class);

    private final PreferenceClient preferenceClient;

    @Value("${app.base-url}")
    private String baseUrl;

    @Value("${mercadopago.mode:sandbox}")
    private String mpMode;

    public MercadoPagoServicio(PreferenceClient preferenceClient) {
        this.preferenceClient = preferenceClient;
    }

    public String crearPreferenciaSandbox(BigDecimal monto, String descripcion) throws MPException, MPApiException {
        log.info("🧾 Iniciando creación de preferencia Mercado Pago...");
        log.info("💰 Monto recibido: {}", monto);
        log.info("📝 Descripción: {}", descripcion);
        log.info("🌍 Base URL: {}", baseUrl);
        log.info("⚙️ Modo Mercado Pago: {}", mpMode);

        // --- ITEM ---
        PreferenceItemRequest item = PreferenceItemRequest.builder()
                .title(descripcion != null && !descripcion.isBlank() ? descripcion : "Orden de prueba")
                .quantity(1)
                .currencyId("COP")
                .unitPrice(monto != null && monto.compareTo(BigDecimal.ZERO) > 0 ? monto : new BigDecimal("10000"))
                .build();

        // --- BACK URLS ---
// --- BACK URLS ---
        String successUrl = baseUrl + "/pago/checkout/success";
        String failureUrl = baseUrl + "/pago/checkout/failure";
        String pendingUrl = baseUrl + "/pago/checkout/pending";

        PreferenceBackUrlsRequest backUrls = PreferenceBackUrlsRequest.builder()
                .success(successUrl)
                .failure(failureUrl)
                .pending(pendingUrl)
                .build();

        log.info("🔙 URLs configuradas:");
        log.info("  ✅ Success: {}", successUrl);
        log.info("  ❌ Failure: {}", failureUrl);
        log.info("  ⏳ Pending: {}", pendingUrl);

        // --- PREFERENCIA ---
        PreferenceRequest request = PreferenceRequest.builder()
                .items(List.of(item))
                .backUrls(backUrls)
                .autoReturn("all")  // "approved" o "all"
                .externalReference("TEST-ORDER-" + System.currentTimeMillis())
                .build();

        log.info("🚀 Enviando solicitud de preferencia a Mercado Pago...");

        Preference preference = preferenceClient.create(request);

        // --- LOG DE RESPUESTA ---
        log.info("✅ Preferencia creada con éxito:");
        log.info("🆔 ID: {}", preference.getId());
        log.info("🔗 init_point: {}", preference.getInitPoint());
        log.info("🧪 sandbox_init_point: {}", preference.getSandboxInitPoint());
        log.info("📦 Estado inicial: {}", preference.getOperationType());
        log.info("🕒 Fecha de creación: {}", preference.getDateCreated());

        // --- SELECCIÓN DE URL SEGÚN MODO ---
        String checkoutUrl;
        if ("sandbox".equalsIgnoreCase(mpMode)) {
            checkoutUrl = preference.getSandboxInitPoint();
            log.info("🧪 Usando URL SANDBOX para checkout.");
        } else {
            checkoutUrl = preference.getInitPoint();
            log.info("🏭 Usando URL PRODUCCIÓN para checkout.");
        }

        if (checkoutUrl == null || checkoutUrl.isBlank()) {
            log.warn("⚠️ URL de checkout vacía, usando fallback init_point.");
            checkoutUrl = preference.getInitPoint();
        }

        log.info("🔗 URL FINAL DE CHECKOUT: {}", checkoutUrl);
        log.info("🎯 Preferencia lista. Redirigiendo al cliente...");

        return checkoutUrl;
    }
}
