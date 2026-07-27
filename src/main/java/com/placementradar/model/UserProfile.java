package com.placementradar.model;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.List;

@Document(collection = "user_profiles")
@Getter
@Setter
@NoArgsConstructor
public class UserProfile {

    @Id
    private String id;

    private String email;                  // used for login lookup only
    private String hashedRegistrationNumber;
    private String hashedPhoneNumber;

    private String branch;
    private double cgpa;
    private int activeBacklogs;
    private List<String> pastCompanyApplications; // company names, for exclusivity-rule checks

    private String googleRefreshTokenEncrypted; // for Gmail/Calendar API access on their behalf
}
