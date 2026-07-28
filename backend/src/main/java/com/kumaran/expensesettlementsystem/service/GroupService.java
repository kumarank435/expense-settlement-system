package com.kumaran.expensesettlementsystem.service;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.kumaran.expensesettlementsystem.dto.AddMemberRequest;
import com.kumaran.expensesettlementsystem.dto.CreateGroupRequest;
import com.kumaran.expensesettlementsystem.dto.GroupResponse;
import com.kumaran.expensesettlementsystem.dto.MemberResponse;
import com.kumaran.expensesettlementsystem.entity.Group;
import com.kumaran.expensesettlementsystem.entity.GroupMember;
import com.kumaran.expensesettlementsystem.entity.User;
import com.kumaran.expensesettlementsystem.repository.GroupMemberRepository;
import com.kumaran.expensesettlementsystem.repository.GroupRepository;
import com.kumaran.expensesettlementsystem.repository.UserRepository;
import com.kumaran.expensesettlementsystem.security.SecurityUtil;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class GroupService {

    private final GroupRepository groupRepository;
    private final GroupMemberRepository groupMemberRepository;
    private final UserRepository userRepository;
    private final SecurityUtil securityUtil;

    public GroupResponse createGroup(CreateGroupRequest request) {
        User currentUser = securityUtil.getCurrentUser();

        Group group = Group.builder()
                .name(request.getName())
                .description(request.getDescription())
                .owner(currentUser)
                .build();

        group = groupRepository.save(group);

        GroupMember ownerMembership = GroupMember.builder()
                .group(group)
                .user(currentUser)
                .role(GroupMember.Role.OWNER)
                .build();

        groupMemberRepository.save(ownerMembership);

        return toGroupResponse(group);
    }

    public GroupResponse getGroup(Long groupId) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        return toGroupResponse(group);
    }

    public List<GroupResponse> getMyGroups() {
        User currentUser = securityUtil.getCurrentUser();

        List<GroupMember> memberships = groupMemberRepository.findByUserId(currentUser.getId());

        return memberships.stream()
                .map(m -> toGroupResponse(m.getGroup()))
                .collect(Collectors.toList());
    }

    public void addMember(Long groupId, AddMemberRequest request) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        User currentUser = securityUtil.getCurrentUser();
        requireOwner(group, currentUser);

        User userToAdd = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new RuntimeException("User with this email not found"));

        boolean alreadyMember = groupMemberRepository
                .findByGroupIdAndUserId(groupId, userToAdd.getId())
                .isPresent();

        if (alreadyMember) {
            throw new RuntimeException("User is already a member of this group");
        }

        GroupMember member = GroupMember.builder()
                .group(group)
                .user(userToAdd)
                .role(GroupMember.Role.MEMBER)
                .build();

        groupMemberRepository.save(member);
    }

    public void removeMember(Long groupId, Long userId) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        User currentUser = securityUtil.getCurrentUser();
        requireOwner(group, currentUser);

        if (group.getOwner().getId().equals(userId)) {
            throw new RuntimeException("Cannot remove the group owner");
        }

        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(groupId, userId)
                .orElseThrow(() -> new RuntimeException("User is not a member of this group"));

        groupMemberRepository.delete(member);
    }

    public void leaveGroup(Long groupId) {
        Group group = groupRepository.findById(groupId)
                .orElseThrow(() -> new RuntimeException("Group not found"));

        User currentUser = securityUtil.getCurrentUser();

        if (group.getOwner().getId().equals(currentUser.getId())) {
            throw new RuntimeException("The group owner cannot leave. Delete the group instead.");
        }

        GroupMember member = groupMemberRepository.findByGroupIdAndUserId(groupId, currentUser.getId())
                .orElseThrow(() -> new RuntimeException("You are not a member of this group"));

        groupMemberRepository.delete(member);
    }

    private void requireOwner(Group group, User user) {
        if (!group.getOwner().getId().equals(user.getId())) {
            throw new RuntimeException("Only the group owner can perform this action");
        }
    }

    private GroupResponse toGroupResponse(Group group) {
        List<GroupMember> members = groupMemberRepository.findByGroupId(group.getId());

        List<MemberResponse> memberResponses = members.stream()
                .map(m -> new MemberResponse(
                        m.getUser().getId(),
                        m.getUser().getName(),
                        m.getUser().getEmail(),
                        m.getRole().name()
                ))
                .collect(Collectors.toList());

        return new GroupResponse(
                group.getId(),
                group.getName(),
                group.getDescription(),
                group.getOwner().getId(),
                group.getOwner().getName(),
                group.getCreatedAt(),
                memberResponses
        );
    }
}