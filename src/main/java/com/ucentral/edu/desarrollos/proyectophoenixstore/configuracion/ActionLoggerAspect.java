package com.ucentral.edu.desarrollos.proyectophoenixstore.configuracion;

import com.itextpdf.text.log.Logger;
import com.itextpdf.text.log.LoggerFactory;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

@Aspect
@Component
public class ActionLoggerAspect {

    private static final Logger logger = LoggerFactory.getLogger(ActionLoggerAspect.class);

    @Around("@annotation(logAction)")
    public Object logUserAction(ProceedingJoinPoint joinPoint, LogAction logAction) throws Throwable {

        // Obtener usuario autenticado
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String usuario = auth != null ? auth.getName() : "usuario-no-autenticado";

        String actionName = logAction.value();
        String method = joinPoint.getSignature().toShortString();

        logger.info("➡ Usuario: {} | Acción: '{}' | Método: {}");

        Object result = joinPoint.proceed();

        logger.info("✔ Usuario: {} | Acción finalizada: {}");

        return result;
    }
}
