package org.example.komatoro.service;

import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.TemporaryEntityDTO.UserDTO;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.dto.response.user.UserWithSettingsDtoResponse;
import org.example.komatoro.model.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Locale;

public interface IUserService {
    UserDTOResponse registration(UserCreateDTORequest userCreateDTO, Locale locale);
    UserWithSettingsDtoResponse updateSettings(UserDetails userDetails, UserSettingsDTORequest updateSettingsDTO);
    UserDTOResponse getById(UserDetails userDetails);
    Long getUserIdFromUserDetails(UserDetails userDetails);
    User getUserFromUserDetails(UserDetails userDetails);
}
