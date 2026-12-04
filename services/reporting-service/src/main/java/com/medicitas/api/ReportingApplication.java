package com.medicitas.api;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableScheduling;
import java.time.Clock;
import java.time.ZoneId;
@SpringBootApplication
@EnableScheduling
public class ReportingApplication {
 public static void main(String[] args){SpringApplication.run(ReportingApplication.class,args);}
 @Bean Clock clinicClock(){return Clock.system(ZoneId.of("America/Lima"));}
}
