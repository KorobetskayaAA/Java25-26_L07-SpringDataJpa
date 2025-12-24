package ru.teamscore.akorobetskaya.springenv;

import org.springframework.context.annotation.*;

@Configuration
@ComponentScan
@PropertySources({
        @PropertySource(value = "classpath:appversion.properties"),
        @PropertySource(
                value = "https://raw.githubusercontent.com/KorobetskayaAA/Java23-T4_02-SpringBasics/refs/heads/master/Demo-Environment/src/main/resources/app.properties",
                encoding = "UTF-8"
        )
})
public class EnvConfig { }
