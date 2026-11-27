/**
 * SPDX-FileCopyrightText: (c) 2000 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.test.util;

import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.constants.DepotRolesConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalServiceUtil;
import com.liferay.depot.service.DepotEntryLocalServiceUtil;
import com.liferay.petra.function.UnsafeBiConsumer;
import com.liferay.petra.function.UnsafeConsumer;
import com.liferay.petra.function.UnsafeRunnable;
import com.liferay.petra.lang.SafeCloseable;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.ResourceConstants;
import com.liferay.portal.kernel.model.Role;
import com.liferay.portal.kernel.model.User;
import com.liferay.portal.kernel.model.role.RoleConstants;
import com.liferay.portal.kernel.security.permission.PermissionChecker;
import com.liferay.portal.kernel.security.permission.PermissionCheckerFactoryUtil;
import com.liferay.portal.kernel.security.permission.PermissionThreadLocal;
import com.liferay.portal.kernel.service.GroupLocalServiceUtil;
import com.liferay.portal.kernel.service.RoleLocalServiceUtil;
import com.liferay.portal.kernel.service.UserGroupRoleLocalServiceUtil;
import com.liferay.portal.kernel.service.UserLocalServiceUtil;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.RoleTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.test.util.UserTestUtil;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;

import java.util.Collections;

/**
 * @author Alejandro Tardín
 */
public class DepotTestUtil {

	public static void withAssetLibraryAdministrator(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withGroupUser(
			depotEntry.getGroupId(),
			DepotRolesConstants.ASSET_LIBRARY_ADMINISTRATOR, unsafeConsumer);
	}

	public static void withAssetLibraryContentReviewer(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withGroupUser(
			depotEntry.getGroupId(),
			DepotRolesConstants.ASSET_LIBRARY_CONTENT_REVIEWER, unsafeConsumer);
	}

	public static void withAssetLibraryMember(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withGroupUser(
			depotEntry.getGroupId(), DepotRolesConstants.ASSET_LIBRARY_MEMBER,
			unsafeConsumer);
	}

	public static void withAssetLibraryOwner(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withGroupUser(
			depotEntry.getGroupId(), DepotRolesConstants.ASSET_LIBRARY_OWNER,
			unsafeConsumer);
	}

	public static void withAssetLibraryPermissions(
			DepotEntry depotEntry, String roleName, String resourceName,
			String actionId, UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		withGroupPermissions(
			depotEntry.getGroup(), roleName, resourceName, actionId,
			unsafeRunnable);
	}

	public static void withDepotUser(
			UnsafeBiConsumer<User, Role, Exception> unsafeBiConsumer)
		throws Exception {

		_withUser(unsafeBiConsumer, RoleConstants.TYPE_DEPOT);
	}

	public static void withDesignLibraryAdministrator(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withDesignLibraryGroupUser(
			depotEntry.getGroupId(),
			DepotRolesConstants.DESIGN_LIBRARY_ADMINISTRATOR, unsafeConsumer);
	}

	public static void withDesignLibraryContentReviewer(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withDesignLibraryGroupUser(
			depotEntry.getGroupId(),
			DepotRolesConstants.DESIGN_LIBRARY_CONTENT_REVIEWER,
			unsafeConsumer);
	}

	public static void withDesignLibraryMember(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withDesignLibraryGroupUser(
			depotEntry.getGroupId(), DepotRolesConstants.DESIGN_LIBRARY_MEMBER,
			unsafeConsumer);
	}

	public static void withDesignLibraryOwner(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withDesignLibraryGroupUser(
			depotEntry.getGroupId(), DepotRolesConstants.DESIGN_LIBRARY_OWNER,
			unsafeConsumer);
	}

	public static void withGroupPermissions(
			Group group, String roleName, String resourceName, String actionId,
			UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		RoleTestUtil.addResourcePermission(
			RoleLocalServiceUtil.getRole(group.getCompanyId(), roleName),
			resourceName, ResourceConstants.SCOPE_GROUP,
			String.valueOf(group.getGroupId()), actionId);

		try {
			unsafeRunnable.run();
		}
		finally {
			RoleTestUtil.removeResourcePermission(
				roleName, resourceName, ResourceConstants.SCOPE_GROUP,
				String.valueOf(group.getGroupId()), actionId);
		}
	}

	public static void withLocalStagingEnabled(
			DepotEntry depotEntry,
			UnsafeConsumer<DepotEntry, Exception> unsafeConsumer)
		throws Exception {

		try {
			unsafeConsumer.accept(
				DepotStagingTestUtil.enableLocalStaging(depotEntry));
		}
		finally {
			DepotStagingTestUtil.disableStaging(depotEntry);
		}
	}

	public static void withLocalStagingEnabled(
			Group group, UnsafeConsumer<Group, Exception> unsafeConsumer)
		throws Exception {

		try {
			unsafeConsumer.accept(
				DepotStagingTestUtil.enableLocalStaging(group));
		}
		finally {
			DepotStagingTestUtil.disableStaging(group);
		}
	}

	public static void withProjectManager(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withProjectGroupUser(
			depotEntry.getGroupId(), DepotRolesConstants.PROJECT_MANAGER,
			unsafeConsumer);
	}

	public static void withProjectMember(
			DepotEntry depotEntry,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withProjectGroupUser(
			depotEntry.getGroupId(), DepotRolesConstants.PROJECT_MEMBER,
			unsafeConsumer);
	}

	public static void withRegularUser(
			UnsafeBiConsumer<User, Role, Exception> unsafeBiConsumer)
		throws Exception {

		_withUser(unsafeBiConsumer, RoleConstants.TYPE_REGULAR);
	}

	public static void withRemoteStagingEnabled(
			DepotEntry liveDepotEntry, Group liveGroup,
			UnsafeBiConsumer<DepotEntry, Group, Exception> unsafeBiConsumer)
		throws Exception {

		withRemoteStagingEnabled(
			liveDepotEntry,
			stagingDepotEntry -> withRemoteStagingEnabled(
				liveGroup,
				stagingGroup -> {
					DepotEntryGroupRelLocalServiceUtil.addDepotEntryGroupRel(
						true, liveDepotEntry.getDepotEntryId(),
						liveGroup.getGroupId(), true);
					DepotEntryGroupRelLocalServiceUtil.addDepotEntryGroupRel(
						true, stagingDepotEntry.getDepotEntryId(),
						stagingGroup.getGroupId(), true);

					unsafeBiConsumer.accept(stagingDepotEntry, stagingGroup);
				}));
	}

	public static void withRemoteStagingEnabled(
			DepotEntry liveDepotEntry,
			UnsafeConsumer<DepotEntry, Exception> unsafeConsumer)
		throws Exception {

		DepotEntry stagingDepotEntry = DepotEntryLocalServiceUtil.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			Collections.emptyMap(), DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());

		try {
			_withRemoteStagingEnabled(
				liveDepotEntry.getGroup(), stagingDepotEntry.getGroup(),
				() -> unsafeConsumer.accept(stagingDepotEntry));
		}
		finally {
			DepotEntryLocalServiceUtil.deleteDepotEntry(stagingDepotEntry);
		}
	}

	public static void withRemoteStagingEnabled(
			Group liveGroup, UnsafeConsumer<Group, Exception> unsafeConsumer)
		throws Exception {

		Group stagingGroup = GroupTestUtil.addGroup();

		try {
			_withRemoteStagingEnabled(
				liveGroup, stagingGroup,
				() -> unsafeConsumer.accept(stagingGroup));
		}
		finally {
			GroupLocalServiceUtil.deleteGroup(stagingGroup);
		}
	}

	public static void withSiteMember(
			Group group, UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		_withGroupUser(
			group.getGroupId(), RoleConstants.SITE_MEMBER, unsafeConsumer);
	}

	private static boolean _isAssignableRole(String roleName) {
		if (roleName.equals(DepotRolesConstants.ASSET_LIBRARY_MEMBER) ||
			roleName.equals(RoleConstants.SITE_MEMBER)) {

			return false;
		}

		return true;
	}

	private static void _withDesignLibraryGroupUser(
			long groupId, String roleName,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		Role role = RoleLocalServiceUtil.getRole(
			TestPropsValues.getCompanyId(), roleName);

		User user = UserTestUtil.addUser();

		UserLocalServiceUtil.addGroupUsers(
			groupId, new long[] {user.getUserId()});

		UserGroupRoleLocalServiceUtil.addUserGroupRoles(
			user.getUserId(), groupId, new long[] {role.getRoleId()});

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user));

			unsafeConsumer.accept(user);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(permissionChecker);

			UserLocalServiceUtil.deleteUser(user);
		}
	}

	private static void _withGroupUser(
			long groupId, String roleName,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		Role role = RoleLocalServiceUtil.getRole(
			TestPropsValues.getCompanyId(), roleName);

		User user = UserTestUtil.addUser();

		if (_isAssignableRole(roleName)) {
			UserGroupRoleLocalServiceUtil.addUserGroupRoles(
				user.getUserId(), groupId, new long[] {role.getRoleId()});
		}

		UserLocalServiceUtil.addGroupUsers(
			groupId, new long[] {user.getUserId()});

		if (_isAssignableRole(roleName)) {
			UserLocalServiceUtil.addRoleUser(role.getRoleId(), user);
		}

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user));

			unsafeConsumer.accept(user);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(permissionChecker);

			UserLocalServiceUtil.deleteUser(user);
		}
	}

	private static void _withProjectGroupUser(
			long groupId, String roleName,
			UnsafeConsumer<User, Exception> unsafeConsumer)
		throws Exception {

		Role role = RoleLocalServiceUtil.fetchRole(
			TestPropsValues.getCompanyId(), roleName);

		if (role == null) {
			RoleLocalServiceUtil.addRole(
				RoleConstants.toSystemRoleExternalReferenceCode(roleName),
				TestPropsValues.getUserId(), null, 0, roleName, null, null,
				RoleConstants.TYPE_DEPOT, DepotRolesConstants.SUBTYPE_PROJECT,
				null);
		}

		_withGroupUser(groupId, roleName, unsafeConsumer);
	}

	private static void _withRemoteStagingEnabled(
			Group liveGroup, Group stagingGroup,
			UnsafeRunnable<Exception> unsafeRunnable)
		throws Exception {

		try (SafeCloseable safeCloseable =
				DepotStagingTestUtil.
					swapTunnelingServletSharedSecretWithSafeCloseable()) {

			DepotStagingTestUtil.enableRemoteStaging(liveGroup, stagingGroup);

			try {
				unsafeRunnable.run();
			}
			finally {
				DepotStagingTestUtil.disableRemoteStaging(stagingGroup);
			}
		}
	}

	private static void _withUser(
			UnsafeBiConsumer<User, Role, Exception> unsafeBiConsumer,
			int roleType)
		throws Exception {

		Role role = RoleTestUtil.addRole(roleType);
		User user = UserTestUtil.addUser();

		UserLocalServiceUtil.addRoleUser(role.getRoleId(), user);

		PermissionChecker permissionChecker =
			PermissionThreadLocal.getPermissionChecker();

		try {
			PermissionThreadLocal.setPermissionChecker(
				PermissionCheckerFactoryUtil.create(user));

			unsafeBiConsumer.accept(user, role);
		}
		finally {
			PermissionThreadLocal.setPermissionChecker(permissionChecker);

			RoleLocalServiceUtil.deleteRole(role);
			UserLocalServiceUtil.deleteUser(user);
		}
	}

}