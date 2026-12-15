package com.inspoworks.ats.api.security.controller;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.bind.annotation.RestController;

import com.inspoworks.ats.api.base.constant.StringIteration;
import com.inspoworks.ats.api.base.controller.BaseCrudController;
import com.inspoworks.ats.api.base.model.Result;
import com.inspoworks.ats.api.dto.PageRequestData;
import com.inspoworks.ats.api.masters.dto.UserDto;
import com.inspoworks.ats.api.security.model.MyProfile;
import com.inspoworks.ats.api.security.model.User;
import com.inspoworks.ats.api.security.service.UserService;

/**
 * 
 * @author sharan
 *
 */
@RestController
public class UserController implements BaseCrudController<User, String> {

	@Autowired(required = true)
	private UserService userService;

	@GetMapping(value = "/users")
	@Override
	@ResponseBody
	public Iterable<User> findAll() {
		return userService.findAll();
	}

	@GetMapping(value = "/users/active")
@ResponseBody
public Iterable<User> findAllActiveUsers() {
    return userService.findAllActiveUsers();
}
	@GetMapping(value = "/login/users")
	@ResponseBody
	public User findByLoginUserDetails() {
		return userService.findByLoginUserDetails();
	}

	@GetMapping(value = "/user_list_values")
	public Iterable<Map<String, String>> userListValue() {
		return userService.findAll().stream().map(o -> {
			HashMap<String, String> map = new HashMap<>();
			map.put("userId", o.getUserId() + StringIteration.SPACE);
			map.put("userName", o.getFirstName() + StringIteration.SPACE + o.getLastName());
			return map;
		}).collect(Collectors.toList());
	}

	@GetMapping(value = "/user_list_value/{roleId}")
	public Iterable<Map<String, String>> userListValue(@PathVariable String roleId) {

		List<User> u = userService.findByRoleId(roleId);
		return u.stream().map(o -> {
			HashMap<String, String> map = new HashMap<>();

			map.put("userId", o.getUserId() + StringIteration.SPACE);
			map.put("userName", o.getFirstName() + StringIteration.SPACE + o.getLastName());

			return map;
		}).collect(Collectors.toList());
	}

	@PostMapping("/emailVerification")
	public Result<User> emailExits(@RequestBody User userEmail) {

		return userService.emailExits(userEmail);

	}

	@PostMapping("/phoneNumberVerification")
	public Result<User> phoneNumberExits(@RequestBody User phone) {

		return userService.phoneNumberExits(phone);

	}

	@GetMapping(value = "/user/byuserId/{userId}")
	@Override
	public User findById(@PathVariable String userId) {
		return userService.findById(userId);
	}

	@GetMapping(value = "myProfile")
	public Result<MyProfile> myProfile() {
		return userService.myProfile();
	}

	@PostMapping(value = "updateMyProfile")
	public Result<MyProfile> myProfileUpdate(@RequestBody MyProfile t) {
		return userService.myProfileUpdate(t);
	}

	@PostMapping(value = "/user")
	@Override
	@ResponseBody
	public Result<User> create(@RequestBody User t) {
		return userService.signUp(t);
	}

	@PostMapping(value = "/user_register")
	@ResponseBody
	public Result<User> register(@RequestBody User t) {
		return userService.create(t);
	}

	@PutMapping(value = "/user")
	@Override
	@ResponseBody
	public Result<User> update(@RequestBody User t) {
		return userService.update(t);
	}

	@PutMapping(value = "/user-profile-image")
	@ResponseBody
	public Result<User> updateUserProfileImage(@RequestBody User t) {
		return userService.updateUserProfileImage(t);
	}

	@DeleteMapping(value = "/user/{userId}")
	@Override
	public Result<User> delete(@PathVariable String userId) {
		return userService.delete(userId);
	}

	@GetMapping("/user/{pageNo}/{pageSize}")
	public List<User> getPaginatedCountries(@PathVariable int pageNo, @PathVariable int pageSize) {

		return userService.findPaginated(pageNo, pageSize);
	}

	@PostMapping("/user/page")
	public Page<User> userPagination(@RequestBody PageRequestData t) {

		return userService.userPagination(t);
	}
	@GetMapping(value="/technician/list")
	public List<UserDto> technicianList(){
		return userService.technicianList();
	}
	
	@GetMapping(value="/users/list")
	public List<UserDto> userList(){
		return userService.userList();
	}
}
