package com.habito_controle.User.service;

import com.habito_controle.Auth.service.VerificationCodeService;
import com.habito_controle.Common.enums.VerificationCodeType;
import com.habito_controle.Email.service.EmailService;
import com.habito_controle.Enums.Codes;
import com.habito_controle.Exceptions.EmailAlreadyExistsException;
import com.habito_controle.User.dto.request.UserRegisterDto;
import com.habito_controle.User.entity.User;
import com.habito_controle.User.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Optional;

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
}

