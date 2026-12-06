package es.pedrazamiguez.splittrip.domain.usecase.group.impl

import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.usecase.group.AddGroupMembersUseCase

class AddGroupMembersUseCaseImpl(
    private val groupRepository: GroupRepository
) : AddGroupMembersUseCase {

    override suspend operator fun invoke(groupId: String, newMembers: List<User>): Result<Unit> = runCatching {
        val pendingUsers = newMembers
            .filter { it.isPending }
            .distinctBy { it.userId }
        groupRepository.addMembers(
            groupId = groupId,
            newMemberIds = newMembers.map { it.userId },
            pendingUsers = pendingUsers
        )
    }
}
