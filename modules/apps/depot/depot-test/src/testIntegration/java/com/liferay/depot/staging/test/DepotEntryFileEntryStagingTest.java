/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.staging.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.list.model.AssetListEntry;
import com.liferay.asset.list.service.AssetListEntryLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.asset.publisher.util.AssetPublisherHelper;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.depot.test.util.DepotStagingTestUtil;
import com.liferay.depot.test.util.DepotTestUtil;
import com.liferay.document.library.constants.DLPortletKeys;
import com.liferay.document.library.kernel.model.DLFileEntry;
import com.liferay.document.library.kernel.model.DLFileEntryMetadata;
import com.liferay.document.library.kernel.model.DLFileEntryType;
import com.liferay.document.library.kernel.model.DLFileEntryTypeConstants;
import com.liferay.document.library.kernel.model.DLFolder;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.model.DLVersionNumberIncrease;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.document.library.kernel.service.DLFileEntryTypeLocalService;
import com.liferay.document.library.util.DLFileEntryTypeUtil;
import com.liferay.document.library.video.external.shortcut.DLVideoExternalShortcut;
import com.liferay.document.library.video.external.shortcut.resolver.DLVideoExternalShortcutResolver;
import com.liferay.dynamic.data.mapping.kernel.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.kernel.DDMFormValues;
import com.liferay.dynamic.data.mapping.kernel.LocalizedValue;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.util.DDMBeanTranslator;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.layout.seo.model.LayoutSEOEntry;
import com.liferay.layout.seo.service.LayoutSEOEntryLocalService;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.repository.model.FileEntry;
import com.liferay.portal.kernel.repository.model.Folder;
import com.liferay.portal.kernel.service.GroupLocalService;
import com.liferay.portal.kernel.service.LayoutLocalService;
import com.liferay.portal.kernel.service.PortletPreferencesLocalService;
import com.liferay.portal.kernel.service.ServiceContext;
import com.liferay.portal.kernel.test.TestInfo;
import com.liferay.portal.kernel.test.rule.AggregateTestRule;
import com.liferay.portal.kernel.test.rule.DeleteAfterTestRun;
import com.liferay.portal.kernel.test.util.GroupTestUtil;
import com.liferay.portal.kernel.test.util.RandomTestUtil;
import com.liferay.portal.kernel.test.util.ServiceContextTestUtil;
import com.liferay.portal.kernel.test.util.TestPropsValues;
import com.liferay.portal.kernel.util.ContentTypes;
import com.liferay.portal.kernel.util.HashMapBuilder;
import com.liferay.portal.kernel.util.LocaleUtil;
import com.liferay.portal.kernel.util.Portal;
import com.liferay.portal.kernel.util.StringUtil;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletPreferences;

import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Before;
import org.junit.ClassRule;
import org.junit.Rule;
import org.junit.Test;
import org.junit.runner.RunWith;

/**
 * @author Veronica Gonzalez
 */
@RunWith(Arquillian.class)
public class DepotEntryFileEntryStagingTest {

	@ClassRule
	@Rule
	public static final AggregateTestRule aggregateTestRule =
		new AggregateTestRule(
			new LiferayIntegrationTestRule(),
			PermissionCheckerMethodTestRule.INSTANCE);

	@Before
	public void setUp() throws Exception {
		_liveDepotEntry = _addDepotEntry();
		_liveGroup = GroupTestUtil.addGroup();
	}

	@Test
	@TestInfo("LPD-XXX")
	public void testRemoteStagedGroupAssetPublisherWithDepotEntryAssetListEntry()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				FileEntry fileEntry = _addFileEntry(
					stagingDepotEntryGroup.getGroupId(),
					DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);

				AssetListEntry assetListEntry =
					_assetListEntryLocalService.addDynamicAssetListEntry(
						null, TestPropsValues.getUserId(),
						stagingDepotEntryGroup.getGroupId(),
						RandomTestUtil.randomString(),
						"anyAssetType=" +
							_portal.getClassNameId(DLFileEntry.class),
						ServiceContextTestUtil.getServiceContext(
							stagingDepotEntryGroup.getGroupId()));

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				Layout layout = LayoutTestUtil.addTypePortletLayout(
					stagingGroup);

				String portletId = LayoutTestUtil.addPortletToLayout(
					layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
					HashMapBuilder.put(
						"assetListEntryExternalReferenceCode",
						new String[] {assetListEntry.getExternalReferenceCode()}
					).put(
						"assetListEntryGroupExternalReferenceCode",
						new String[] {
							stagingDepotEntryGroup.getExternalReferenceCode()
						}
					).put(
						"selectionStyle", new String[] {"asset-list"}
					).build());

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				PortletPreferences livePortletPreferences =
					_getLivePortletPreferences(layout, portletId);

				Assert.assertEquals(
					assetListEntry.getExternalReferenceCode(),
					livePortletPreferences.getValue(
						"assetListEntryExternalReferenceCode", null));
				Assert.assertEquals(
					liveDepotEntryGroup.getExternalReferenceCode(),
					livePortletPreferences.getValue(
						"assetListEntryGroupExternalReferenceCode", null));

				Assert.assertNotNull(
					_assetListEntryLocalService.
						fetchAssetListEntryByExternalReferenceCode(
							assetListEntry.getExternalReferenceCode(),
							liveDepotEntryGroup.getGroupId()));

				String urlTitle = StringUtil.toLowerCase(
					RandomTestUtil.randomString());

				_updateFileEntry(fileEntry, fileEntry.getTitle(), urlTitle);

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);
				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				_assertLiveURLTitle(fileEntry, liveDepotEntryGroup, urlTitle);
			});
	}

	@Test
	@TestInfo({"LPD-XXX", "LPS-124892"})
	public void testRemoteStagedGroupAssetPublisherWithDepotEntryFileEntries()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				Folder folder = _addFolder(stagingDepotEntryGroup.getGroupId());

				_addFileEntry(
					stagingDepotEntryGroup.getGroupId(), folder.getFolderId());

				FileEntry fileEntry = _addFileEntry(
					stagingDepotEntryGroup.getGroupId(),
					DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);

				String description = RandomTestUtil.randomString();

				_dlAppLocalService.updateFileEntry(
					TestPropsValues.getUserId(), fileEntry.getFileEntryId(),
					fileEntry.getFileName(), fileEntry.getMimeType(),
					fileEntry.getTitle(), fileEntry.getTitle(), description,
					StringPool.BLANK, DLVersionNumberIncrease.MINOR,
					(byte[])null, null, null, null,
					ServiceContextTestUtil.getServiceContext(
						stagingDepotEntryGroup.getGroupId()));

				String url = "https://www.youtube.com/watch?v=HOdbzGCI5ME";

				FileEntry videoFileEntry = _dlAppLocalService.addFileEntry(
					null, TestPropsValues.getUserId(),
					stagingDepotEntryGroup.getGroupId(),
					DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					RandomTestUtil.randomString(),
					ContentTypes.
						APPLICATION_VND_LIFERAY_VIDEO_EXTERNAL_SHORTCUT_HTML,
					RandomTestUtil.randomString(), StringPool.BLANK,
					StringPool.BLANK, StringPool.BLANK,
					RandomTestUtil.randomBytes(), null, null, null,
					_getVideoExternalShortcutServiceContext(
						stagingDepotEntryGroup, url));

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				String[] assetEntryXmls = {
					_getAssetEntryXml(DLFolder.class, folder.getUuid()),
					_getAssetEntryXml(DLFileEntry.class, fileEntry.getUuid()),
					_getAssetEntryXml(
						DLFileEntry.class, videoFileEntry.getUuid())
				};

				Layout layout = LayoutTestUtil.addTypePortletLayout(
					stagingGroup);

				String portletId = LayoutTestUtil.addPortletToLayout(
					layout, AssetPublisherPortletKeys.ASSET_PUBLISHER,
					HashMapBuilder.put(
						"assetEntryXml", assetEntryXmls
					).put(
						"scopeIds",
						new String[] {
							AssetPublisherHelper.SCOPE_ID_GROUP_PREFIX +
								GroupConstants.DEFAULT,
							AssetPublisherHelper.SCOPE_ID_GROUP_PREFIX +
								stagingDepotEntryGroup.getGroupId()
						}
					).put(
						"selectionStyle", new String[] {"manual"}
					).build());

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				PortletPreferences livePortletPreferences =
					_getLivePortletPreferences(layout, portletId);

				Assert.assertArrayEquals(
					assetEntryXmls,
					livePortletPreferences.getValues("assetEntryXml", null));
				Assert.assertArrayEquals(
					new String[] {
						AssetPublisherHelper.SCOPE_ID_GROUP_PREFIX +
							GroupConstants.DEFAULT,
						AssetPublisherHelper.SCOPE_ID_GROUP_PREFIX +
							liveDepotEntryGroup.getGroupId()
					},
					livePortletPreferences.getValues("scopeIds", null));

				for (String classUuid :
						new String[] {
							folder.getUuid(), fileEntry.getUuid(),
							videoFileEntry.getUuid()
						}) {

					Assert.assertNotNull(
						_assetEntryLocalService.fetchEntry(
							liveDepotEntryGroup.getGroupId(), classUuid));
				}

				FileEntry liveFileEntry =
					_dlAppLocalService.getFileEntryByUuidAndGroupId(
						fileEntry.getUuid(), liveDepotEntryGroup.getGroupId());

				Assert.assertEquals(
					description, liveFileEntry.getDescription());
				Assert.assertEquals("1.1", liveFileEntry.getVersion());

				FileEntry liveVideoFileEntry =
					_dlAppLocalService.getFileEntryByUuidAndGroupId(
						videoFileEntry.getUuid(),
						liveDepotEntryGroup.getGroupId());

				DLVideoExternalShortcut dlVideoExternalShortcut =
					_dlVideoExternalShortcutResolver.resolve(
						liveVideoFileEntry.getFileVersion());

				Assert.assertEquals(url, dlVideoExternalShortcut.getURL());

				String title = RandomTestUtil.randomString();

				_updateFileEntry(fileEntry, title, fileEntry.getTitle());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);
				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				liveFileEntry = _dlAppLocalService.getFileEntryByUuidAndGroupId(
					fileEntry.getUuid(), liveDepotEntryGroup.getGroupId());

				Assert.assertEquals(title, liveFileEntry.getTitle());

				_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);
				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				Assert.assertNull(
					_assetEntryLocalService.fetchEntry(
						liveDepotEntryGroup.getGroupId(), fileEntry.getUuid()));
			});
	}

	@Test
	@TestInfo("LPD-XXX")
	public void testRemoteStagedGroupDLPortletWithDepotEntryFolder()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				Folder folder = _addFolder(stagingDepotEntryGroup.getGroupId());

				FileEntry fileEntry = _addFileEntry(
					stagingDepotEntryGroup.getGroupId(), folder.getFolderId());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				Layout layout = LayoutTestUtil.addTypePortletLayout(
					stagingGroup);

				String portletId = LayoutTestUtil.addPortletToLayout(
					layout, DLPortletKeys.DOCUMENT_LIBRARY,
					HashMapBuilder.put(
						"rootFolderExternalReferenceCode",
						new String[] {folder.getExternalReferenceCode()}
					).put(
						"selectedGroupExternalReferenceCode",
						new String[] {
							stagingDepotEntryGroup.getExternalReferenceCode()
						}
					).build());

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				_assertLiveDLPortletRootFolder(
					folder, liveDepotEntryGroup, layout, portletId);

				String title = RandomTestUtil.randomString();

				_updateFileEntry(fileEntry, title, fileEntry.getTitle());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				FileEntry liveFileEntry =
					_dlAppLocalService.getFileEntryByUuidAndGroupId(
						fileEntry.getUuid(), liveDepotEntryGroup.getGroupId());

				Assert.assertEquals(title, liveFileEntry.getTitle());

				_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				Assert.assertNull(
					_dlAppLocalService.fetchFileEntryByUuidAndGroupId(
						fileEntry.getUuid(), liveDepotEntryGroup.getGroupId()));

				_secondLiveDepotEntry = _addDepotEntry();

				Group secondLiveDepotEntryGroup =
					_secondLiveDepotEntry.getGroup();

				DepotTestUtil.withRemoteStagingEnabled(
					_secondLiveDepotEntry,
					secondStagingDepotEntry -> {
						_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
							true, _secondLiveDepotEntry.getDepotEntryId(),
							_liveGroup.getGroupId(), true);
						_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
							true, secondStagingDepotEntry.getDepotEntryId(),
							stagingGroup.getGroupId(), true);

						Group secondStagingDepotEntryGroup =
							secondStagingDepotEntry.getGroup();

						Folder secondFolder = _addFolder(
							secondStagingDepotEntryGroup.getGroupId());

						_addFileEntry(
							secondStagingDepotEntryGroup.getGroupId(),
							secondFolder.getFolderId());

						DepotStagingTestUtil.publishLayouts(
							secondStagingDepotEntryGroup,
							secondLiveDepotEntryGroup);

						LayoutTestUtil.updateLayoutPortletPreferences(
							layout, portletId,
							HashMapBuilder.put(
								"rootFolderExternalReferenceCode",
								secondFolder.getExternalReferenceCode()
							).put(
								"selectedGroupExternalReferenceCode",
								secondStagingDepotEntryGroup.
									getExternalReferenceCode()
							).build());

						DepotStagingTestUtil.publishLayouts(
							stagingGroup, _liveGroup);

						_assertLiveDLPortletRootFolder(
							secondFolder, secondLiveDepotEntryGroup, layout,
							portletId);
					});
			});
	}

	@Test
	@TestInfo("LPD-XXX")
	public void testRemoteStagedGroupFileEntryWithDepotEntryFileEntryType()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
					stagingDepotEntryGroup.getGroupId(),
					DLFileEntryMetadata.class.getName());

				DLFileEntryType dlFileEntryType =
					_dlFileEntryTypeLocalService.addFileEntryType(
						null, TestPropsValues.getUserId(),
						stagingDepotEntryGroup.getGroupId(),
						ddmStructure.getStructureId(), null,
						HashMapBuilder.put(
							LocaleUtil.getDefault(),
							RandomTestUtil.randomString()
						).build(),
						Collections.emptyMap(),
						DLFileEntryTypeConstants.FILE_ENTRY_TYPE_SCOPE_DEFAULT,
						ServiceContextTestUtil.getServiceContext(
							stagingDepotEntryGroup.getGroupId()));

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				ServiceContext serviceContext =
					ServiceContextTestUtil.getServiceContext(
						stagingGroup.getGroupId());

				serviceContext.setAttribute(
					"fileEntryTypeId", dlFileEntryType.getFileEntryTypeId());

				FileEntry fileEntry = _dlAppLocalService.addFileEntry(
					null, TestPropsValues.getUserId(),
					stagingGroup.getGroupId(),
					DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					StringUtil.randomString(), ContentTypes.TEXT_PLAIN,
					RandomTestUtil.randomBytes(), null, null, null,
					serviceContext);

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				FileEntry liveFileEntry =
					_dlAppLocalService.getFileEntryByUuidAndGroupId(
						fileEntry.getUuid(), _liveGroup.getGroupId());

				DLFileEntry liveDLFileEntry =
					(DLFileEntry)liveFileEntry.getModel();

				DLFileEntryType liveDLFileEntryType =
					_dlFileEntryTypeLocalService.getFileEntryType(
						liveDLFileEntry.getFileEntryTypeId());

				Assert.assertEquals(
					liveDepotEntryGroup.getGroupId(),
					liveDLFileEntryType.getGroupId());
				Assert.assertEquals(
					dlFileEntryType.getUuid(), liveDLFileEntryType.getUuid());
			});
	}

	@Test
	@TestInfo("LPD-XXX")
	public void testRemoteStagedGroupLayoutSEOEntryWithDepotEntryFileEntry()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				FileEntry fileEntry = _addFileEntry(
					stagingDepotEntryGroup.getGroupId(),
					DLFolderConstants.DEFAULT_PARENT_FOLDER_ID);

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				Layout layout = LayoutTestUtil.addTypePortletLayout(
					stagingGroup);

				_layoutSEOEntryLocalService.updateLayoutSEOEntry(
					TestPropsValues.getUserId(), stagingGroup.getGroupId(),
					false, layout.getLayoutId(), false, Collections.emptyMap(),
					Collections.emptyMap(),
					fileEntry.getExternalReferenceCode(),
					stagingDepotEntryGroup.getExternalReferenceCode(), false,
					Collections.emptyMap(),
					ServiceContextTestUtil.getServiceContext(
						stagingGroup.getGroupId()));

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				Layout liveLayout =
					_layoutLocalService.getLayoutByUuidAndGroupId(
						layout.getUuid(), _liveGroup.getGroupId(), false);

				LayoutSEOEntry liveLayoutSEOEntry =
					_layoutSEOEntryLocalService.fetchLayoutSEOEntry(liveLayout);

				Assert.assertEquals(
					fileEntry.getExternalReferenceCode(),
					liveLayoutSEOEntry.getOpenGraphImageFileEntryERC());
				Assert.assertEquals(
					liveDepotEntryGroup.getExternalReferenceCode(),
					liveLayoutSEOEntry.getOpenGraphImageFileEntryScopeERC());

				Assert.assertNotNull(
					_dlAppLocalService.getFileEntryByExternalReferenceCode(
						fileEntry.getExternalReferenceCode(),
						liveDepotEntryGroup.getGroupId()));
			});
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			Collections.emptyMap(), DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());
	}

	private FileEntry _addFileEntry(long groupId, long folderId)
		throws Exception {

		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), groupId, folderId,
			StringUtil.randomString(), ContentTypes.TEXT_PLAIN,
			StringUtil.randomString(), StringPool.BLANK,
			StringUtil.randomString(), StringPool.BLANK,
			RandomTestUtil.randomBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private Folder _addFolder(long groupId) throws Exception {
		return _dlAppLocalService.addFolder(
			null, TestPropsValues.getUserId(), groupId,
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			RandomTestUtil.randomString(), StringPool.BLANK,
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private void _assertLiveDLPortletRootFolder(
			Folder folder, Group liveDepotEntryGroup, Layout layout,
			String portletId)
		throws Exception {

		PortletPreferences livePortletPreferences = _getLivePortletPreferences(
			layout, portletId);

		Assert.assertEquals(
			folder.getExternalReferenceCode(),
			livePortletPreferences.getValue(
				"rootFolderExternalReferenceCode", null));
		Assert.assertEquals(
			liveDepotEntryGroup.getExternalReferenceCode(),
			livePortletPreferences.getValue(
				"selectedGroupExternalReferenceCode", null));

		Folder liveFolder = _dlAppLocalService.getFolderByExternalReferenceCode(
			folder.getExternalReferenceCode(),
			liveDepotEntryGroup.getGroupId());

		Assert.assertEquals(folder.getUuid(), liveFolder.getUuid());
	}

	private void _assertLiveURLTitle(
			FileEntry fileEntry, Group liveDepotEntryGroup, String urlTitle)
		throws Exception {

		FileEntry liveFileEntry =
			_dlAppLocalService.getFileEntryByUuidAndGroupId(
				fileEntry.getUuid(), liveDepotEntryGroup.getGroupId());

		FriendlyURLEntry friendlyURLEntry =
			_friendlyURLEntryLocalService.getMainFriendlyURLEntry(
				_portal.getClassNameId(FileEntry.class),
				liveFileEntry.getFileEntryId());

		Assert.assertEquals(urlTitle, friendlyURLEntry.getUrlTitle());
	}

	private DDMFormFieldValue _createDDMFormFieldValue(
		String name, String value) {

		DDMFormFieldValue ddmFormFieldValue = new DDMFormFieldValue();

		ddmFormFieldValue.setName(name);

		LocalizedValue localizedValue = new LocalizedValue(
			LocaleUtil.getSiteDefault());

		localizedValue.addString(LocaleUtil.getSiteDefault(), value);

		ddmFormFieldValue.setValue(localizedValue);

		return ddmFormFieldValue;
	}

	private String _getAssetEntryXml(Class<?> clazz, String classUuid) {
		return StringBundler.concat(
			"<?xml version=\"1.0\"?><asset-entry><asset-entry-type>",
			clazz.getName(), "</asset-entry-type><asset-entry-uuid>", classUuid,
			"</asset-entry-uuid></asset-entry>");
	}

	private PortletPreferences _getLivePortletPreferences(
			Layout layout, String portletId)
		throws Exception {

		Layout liveLayout = _layoutLocalService.getLayoutByUuidAndGroupId(
			layout.getUuid(), _liveGroup.getGroupId(), false);

		return _portletPreferencesLocalService.fetchPreferences(
			_portletPreferencesFactory.getPortletPreferencesIds(
				liveLayout.getCompanyId(), liveLayout.getGroupId(), 0,
				liveLayout.getPlid(), portletId));
	}

	private ServiceContext _getVideoExternalShortcutServiceContext(
			Group group, String url)
		throws Exception {

		Group companyGroup = _groupLocalService.getCompanyGroup(
			group.getCompanyId());

		DLFileEntryType dlFileEntryType =
			_dlFileEntryTypeLocalService.getFileEntryType(
				companyGroup.getGroupId(), "DL_VIDEO_EXTERNAL_SHORTCUT");

		List<DDMStructure> ddmStructures = DLFileEntryTypeUtil.getDDMStructures(
			dlFileEntryType);

		DDMStructure ddmStructure = ddmStructures.get(0);

		DDMFormValues ddmFormValues = new DDMFormValues(
			_ddmBeanTranslator.translate(ddmStructure.getDDMForm()));

		ddmFormValues.addAvailableLocale(LocaleUtil.getSiteDefault());
		ddmFormValues.addDDMFormFieldValue(
			_createDDMFormFieldValue("HTML", RandomTestUtil.randomString()));
		ddmFormValues.addDDMFormFieldValue(
			_createDDMFormFieldValue("URL", url));
		ddmFormValues.setDefaultLocale(LocaleUtil.getSiteDefault());

		ServiceContext serviceContext =
			ServiceContextTestUtil.getServiceContext(group.getGroupId());

		serviceContext.setAttribute(
			DDMFormValues.class.getName() + StringPool.POUND +
				ddmStructure.getStructureId(),
			ddmFormValues);
		serviceContext.setAttribute(
			"fileEntryTypeId", dlFileEntryType.getFileEntryTypeId());

		return serviceContext;
	}

	private void _updateFileEntry(
			FileEntry fileEntry, String title, String urlTitle)
		throws Exception {

		_dlAppLocalService.updateFileEntry(
			TestPropsValues.getUserId(), fileEntry.getFileEntryId(),
			StringUtil.randomString(), ContentTypes.TEXT_PLAIN, title, urlTitle,
			StringPool.BLANK, StringPool.BLANK, DLVersionNumberIncrease.MINOR,
			RandomTestUtil.randomBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(fileEntry.getGroupId()));
	}

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetListEntryLocalService _assetListEntryLocalService;

	@Inject
	private DDMBeanTranslator _ddmBeanTranslator;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private DLFileEntryTypeLocalService _dlFileEntryTypeLocalService;

	@Inject
	private DLVideoExternalShortcutResolver _dlVideoExternalShortcutResolver;

	@Inject
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Inject
	private GroupLocalService _groupLocalService;

	@Inject
	private LayoutLocalService _layoutLocalService;

	@Inject
	private LayoutSEOEntryLocalService _layoutSEOEntryLocalService;

	@DeleteAfterTestRun
	private DepotEntry _liveDepotEntry;

	@DeleteAfterTestRun
	private Group _liveGroup;

	@Inject
	private Portal _portal;

	@Inject
	private PortletPreferencesFactory _portletPreferencesFactory;

	@Inject
	private PortletPreferencesLocalService _portletPreferencesLocalService;

	@DeleteAfterTestRun
	private DepotEntry _secondLiveDepotEntry;

}