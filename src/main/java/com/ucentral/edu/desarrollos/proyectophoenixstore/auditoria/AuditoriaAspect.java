package com.ucentral.edu.desarrollos.proyectophoenixstore.auditoria;

import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;

@Aspect
@Component
public class AuditoriaAspect {

    @AfterReturning("@annotation(auditable)")
    public void logAction(JoinPoint joinPoint, Auditable auditable) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String user = (auth != null) ? auth.getName() : "ANÓNIMO";
        String method = joinPoint.getSignature().toShortString();
        String action = auditable.action();

        System.out.printf("[%s] Usuario: %s - Acción: %s - Método: %s%n",
                LocalDateTime.now(), user, action, method);
    }
}
