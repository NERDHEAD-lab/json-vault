package kr.nerdlab.vault.core.config;

import kr.nerdlab.vault.core.controller.ComponentController;
import org.springframework.beans.factory.SmartInitializingSingleton;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.support.AbstractBeanDefinition;
import org.springframework.beans.factory.support.BeanDefinitionBuilder;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.lang.reflect.Method;

@Configuration
public class ComponentControllerRegistrar implements SmartInitializingSingleton {

    private final DefaultListableBeanFactory beanFactory;
    private final RequestMappingHandlerMapping handlerMapping;
    private final ServerConfig serverConfig;

    public ComponentControllerRegistrar(DefaultListableBeanFactory beanFactory,
                                        @Qualifier("requestMappingHandlerMapping")
                                        RequestMappingHandlerMapping handlerMapping,
                                        ServerConfig serverConfig) {
        this.beanFactory = beanFactory;
        this.handlerMapping = handlerMapping;
        this.serverConfig = serverConfig;
    }

    @Override
    public void afterSingletonsInstantiated() {
        for (ServerConfig.Component comp : serverConfig.getComponents()) {
            String beanName = "componentController#" + comp.getId();
            if (beanFactory.containsSingleton(beanName)) continue;

//            ComponentController controller = new ComponentController(comp);
//            beanFactory.registerSingleton(beanName, controller);
            AbstractBeanDefinition bd = BeanDefinitionBuilder.rootBeanDefinition(ComponentController.class)
                    .addConstructorArgValue(comp)
                    .setAutowireMode(AbstractBeanDefinition.AUTOWIRE_CONSTRUCTOR)
                    .setScope("singleton")
                    .getBeanDefinition();

            beanFactory.registerBeanDefinition(beanName, bd);
            ComponentController controller = (ComponentController) beanFactory.getBean(beanName);

            registerWithPrefix(beanName, controller, normalize(comp.getPath()));
        }
    }

    private void registerWithPrefix(String beanName, Object controller, String prefix) {
        Class<?> clazz = controller.getClass();

        RequestMappingInfo.BuilderConfiguration cfg = new RequestMappingInfo.BuilderConfiguration();
        cfg.setPatternParser(handlerMapping.getPatternParser());

        RequestMappingInfo prefixInfo = RequestMappingInfo.paths(prefix).options(cfg).build();

        RequestMappingInfo classInfo = buildFrom(AnnotatedElementUtils
                .findMergedAnnotation(clazz, RequestMapping.class), cfg);

        for (Method m : clazz.getMethods()) {
            RequestMapping rm = AnnotatedElementUtils.findMergedAnnotation(m, RequestMapping.class);
            if (rm == null) continue;

            RequestMappingInfo methodInfo = buildFrom(rm, cfg);

            RequestMappingInfo finalInfo = prefixInfo.combine(classInfo).combine(methodInfo);

            handlerMapping.registerMapping(finalInfo, beanName, m);
        }
    }

    private RequestMappingInfo buildFrom(RequestMapping ann, RequestMappingInfo.BuilderConfiguration cfg) {
        if (ann == null) return RequestMappingInfo.paths().options(cfg).build();
        return RequestMappingInfo.paths(ann.path().length > 0 ? ann.path() : ann.value())
                .methods(ann.method())
                .params(ann.params())
                .headers(ann.headers())
                .consumes(ann.consumes())
                .produces(ann.produces())
                .options(cfg)
                .build();
    }

    private String normalize(String p) {
        String s = (p == null || p.isBlank()) ? "/" : p.trim();
        if (!s.startsWith("/")) s = "/" + s;
        if (s.endsWith("/") && s.length() > 1) s = s.substring(0, s.length() - 1);
        return s;
    }
}
