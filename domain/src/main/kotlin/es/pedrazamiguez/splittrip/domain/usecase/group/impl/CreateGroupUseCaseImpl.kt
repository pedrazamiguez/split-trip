package es.pedrazamiguez.splittrip.domain.usecase.group.impl

import es.pedrazamiguez.splittrip.domain.model.Group
import es.pedrazamiguez.splittrip.domain.model.User
import es.pedrazamiguez.splittrip.domain.repository.GroupRepository
import es.pedrazamiguez.splittrip.domain.repository.UserPreferenceRepository
import es.pedrazamiguez.splittrip.domain.usecase.group.CreateGroupUseCase
import java.time.YearMonth

class CreateGroupUseCaseImpl(
    private val groupRepository: GroupRepository,
    private val userPreferenceRepository: UserPreferenceRepository,
    private val yearMonthProvider: () -> YearMonth = { YearMonth.now() }
) : CreateGroupUseCase {

    override suspend operator fun invoke(group: Group, members: List<User>): Result<String> = runCatching {
        val pendingUsers = members
            .filter { it.isPending }
            .distinctBy { it.userId }
        val groupId = groupRepository.createGroup(group, pendingUsers)
        if (!group.mainImagePath.isNullOrBlank()) {
            userPreferenceRepository.incrementMonthlyManualReceiptAttachmentCount(yearMonthProvider())
        }
        groupId
    }
}
