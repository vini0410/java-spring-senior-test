package com.senior.infrastructure.logging;

import java.lang.reflect.Method;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.aop.support.AopUtils;
import org.springframework.core.DefaultParameterNameDiscoverer;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.bind.annotation.RestController;

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
class InvocationLoggingAspect {
    private final InvocationLogger logger;
    private final DefaultParameterNameDiscoverer parameterNames = new DefaultParameterNameDiscoverer();

    InvocationLoggingAspect(InvocationLogger logger) {
        this.logger = logger;
    }

    @Around("(@within(org.springframework.web.bind.annotation.RestController) "
            + "&& !@annotation(org.springframework.web.bind.annotation.ExceptionHandler)) "
            + "|| execution(public * com.senior.application..*Service.*(..)) "
            + "|| execution(public * com.senior.application..*UseCase.*(..))")
    Object log(ProceedingJoinPoint joinPoint) throws Throwable {
        Class<?> targetClass = AopUtils.getTargetClass(joinPoint.getTarget());
        Method method = AopUtils.getMostSpecificMethod(
                ((MethodSignature) joinPoint.getSignature()).getMethod(), targetClass);
        String layer = targetClass.isAnnotationPresent(RestController.class) ? "controller" : "usecase";
        String id = UUID.randomUUID().toString();
        logger.input(layer, targetClass.getName(), method.getName(), id,
                parameterNames.getParameterNames(method), joinPoint.getArgs());
        try {
            Object result = joinPoint.proceed();
            logger.output(layer, targetClass.getName(), method.getName(), id, result);
            return result;
        } catch (Throwable failure) {
            logger.error(layer, targetClass.getName(), method.getName(), id, failure);
            throw failure;
        }
    }
}
