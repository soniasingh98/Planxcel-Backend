package com.planxcel.planxcel.dtos;

import lombok.*;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TeamResponse {

    private AuthResponse lead;
    private List<AuthResponse> employees;
    private Integer totalMembers;
}