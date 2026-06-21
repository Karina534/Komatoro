package org.example.komatoro.service;

import org.example.komatoro.dto.request.user.ChangeEmail;
import org.example.komatoro.dto.request.user.UserCreateDTORequest;
import org.example.komatoro.dto.request.userSettings.UserSettingsDTORequest;
import org.example.komatoro.dto.response.user.PhotoDTO;
import org.example.komatoro.dto.response.user.UserDTOResponse;
import org.example.komatoro.dto.response.user.UserWithSettingsDtoResponse;
import org.example.komatoro.model.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;

public interface IUserService {
    UserDTOResponse registration(UserCreateDTORequest userCreateDTO, Locale locale);
    UserWithSettingsDtoResponse updateSettings(UserDetails userDetails, UserSettingsDTORequest updateSettingsDTO);
    UserDTOResponse getById(UserDetails userDetails);
    Long getUserIdFromUserDetails(UserDetails userDetails);
    User getUserFromUserDetails(UserDetails userDetails);
    String uploadPhoto(UserDetails userDetails, MultipartFile file);
    PhotoDTO getPhoto(UserDetails userDetails);
    void removePhoto(UserDetails userDetails);
    String changeEmail(UserDetails userDetails, ChangeEmail changeEmail, Locale locale);
}
