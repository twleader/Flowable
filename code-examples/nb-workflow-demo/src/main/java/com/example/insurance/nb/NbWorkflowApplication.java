package com.example.insurance.nb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class NbWorkflowApplication {
    public static void main(String[] args) {
        var context = SpringApplication.run(NbWorkflowApplication.class, args);
        if (context.getEnvironment().matchesProfiles("walkthrough")) context.close();
    }
}
