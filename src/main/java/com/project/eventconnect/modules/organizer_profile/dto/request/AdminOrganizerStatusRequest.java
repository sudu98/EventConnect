package com.project.eventconnect.modules.organizer_profile.dto.request;


import com.project.eventconnect.modules.organizer_profile.enums.OrganizerStatus;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.io.Serializable;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class AdminOrganizerStatusRequest implements Serializable {

    @NotNull(message = "Organizer status is required")
    private OrganizerStatus organizerStatus;
}
