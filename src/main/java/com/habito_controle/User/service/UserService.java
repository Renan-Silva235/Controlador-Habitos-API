package com.habito_controle.User.service;

import com.habito_controle.Auth.service.VerificationCodeService;
import com.habito_controle.Common.enums.VerificationCodeType;
import com.habito_controle.Email.service.EmailService;
import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.EmailAlreadyExistsException;
import com.habito_controle.Exceptions.UnauthorizedException;
import com.habito_controle.User.dto.request.UserRegisterDto;
import com.habito_controle.User.dto.response.UserResponseDto;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private VerificationCodeService verificationCodeService;

    @Autowired
    private EmailService emailService;

    public void registerUser(UserRegisterDto userRegisterDto){
        Optional<User> existingUser = userRepository.findByEmail(userRegisterDto.email());

        User user;
        if (existingUser.isPresent()) {
            user = existingUser.get();
            if (user.isEmailVerified()) {
                throw new EmailAlreadyExistsException(Codes.INVALID_ARGUMENTS_EMAILALREADYEXIST);
            }
            user.setName(userRegisterDto.name());
            user.setPassword(this.passwordEncoder.encode(userRegisterDto.password()));
        } else {
            user = new User();
            user.setName(userRegisterDto.name());
            user.setEmail(userRegisterDto.email());
            user.setPassword(this.passwordEncoder.encode(userRegisterDto.password()));
        }

        this.userRepository.save(user);

        String code = verificationCodeService.generateCode(user, VerificationCodeType.EMAIL_VERIFICATION);
        emailService.sendVerificationCode(user.getEmail(), code);
    }

    @Transactional(readOnly = true)
    public UserResponseDto getMe(UUID userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new UnauthorizedException(Codes.UNAUTHORIZED_LOGIN));

        return new UserResponseDto(user.getName(), user.getEmail());
    }
}