/**
 * SPDX-FileCopyrightText: (c) 2026 Liferay, Inc. https://liferay.com
 * SPDX-License-Identifier: LGPL-2.1-or-later OR LicenseRef-Liferay-DXP-EULA-2.0.0-2023-06
 */

package com.liferay.depot.staging.test;

import com.liferay.arquillian.extension.junit.bridge.junit.Arquillian;
import com.liferay.asset.kernel.model.AssetCategory;
import com.liferay.asset.kernel.model.AssetVocabulary;
import com.liferay.asset.kernel.service.AssetCategoryLocalService;
import com.liferay.asset.kernel.service.AssetEntryLocalService;
import com.liferay.asset.kernel.service.AssetVocabularyLocalService;
import com.liferay.asset.publisher.constants.AssetPublisherPortletKeys;
import com.liferay.asset.publisher.util.AssetPublisherHelper;
import com.liferay.depot.constants.DepotConstants;
import com.liferay.depot.model.DepotEntry;
import com.liferay.depot.service.DepotEntryGroupRelLocalService;
import com.liferay.depot.service.DepotEntryLocalService;
import com.liferay.depot.test.util.DepotStagingTestUtil;
import com.liferay.depot.test.util.DepotTestUtil;
import com.liferay.document.library.kernel.model.DLFolderConstants;
import com.liferay.document.library.kernel.model.DLVersionNumberIncrease;
import com.liferay.document.library.kernel.service.DLAppLocalService;
import com.liferay.dynamic.data.mapping.form.field.type.constants.DDMFormFieldTypeConstants;
import com.liferay.dynamic.data.mapping.model.DDMForm;
import com.liferay.dynamic.data.mapping.model.DDMStructure;
import com.liferay.dynamic.data.mapping.model.DDMTemplate;
import com.liferay.dynamic.data.mapping.model.Value;
import com.liferay.dynamic.data.mapping.storage.DDMFormFieldValue;
import com.liferay.dynamic.data.mapping.storage.DDMFormValues;
import com.liferay.dynamic.data.mapping.test.util.DDMFormTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMStructureTestUtil;
import com.liferay.dynamic.data.mapping.test.util.DDMTemplateTestUtil;
import com.liferay.friendly.url.model.FriendlyURLEntry;
import com.liferay.friendly.url.service.FriendlyURLEntryLocalService;
import com.liferay.journal.constants.JournalFolderConstants;
import com.liferay.journal.model.JournalArticle;
import com.liferay.journal.model.JournalFolder;
import com.liferay.journal.service.JournalArticleLocalService;
import com.liferay.journal.service.JournalFolderLocalService;
import com.liferay.journal.test.util.JournalTestUtil;
import com.liferay.layout.test.util.LayoutTestUtil;
import com.liferay.petra.string.StringBundler;
import com.liferay.petra.string.StringPool;
import com.liferay.portal.kernel.json.JSONFactory;
import com.liferay.portal.kernel.json.JSONObject;
import com.liferay.portal.kernel.json.JSONUtil;
import com.liferay.portal.kernel.model.Group;
import com.liferay.portal.kernel.model.GroupConstants;
import com.liferay.portal.kernel.model.Layout;
import com.liferay.portal.kernel.portlet.PortletPreferencesFactory;
import com.liferay.portal.kernel.repository.model.FileEntry;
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
import com.liferay.portal.kernel.workflow.WorkflowConstants;
import com.liferay.portal.test.rule.Inject;
import com.liferay.portal.test.rule.LiferayIntegrationTestRule;
import com.liferay.portal.test.rule.PermissionCheckerMethodTestRule;

import jakarta.portlet.PortletPreferences;

import java.util.Collections;
import java.util.List;
import java.util.Map;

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
public class DepotEntryJournalArticleStagingTest {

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
	@TestInfo("LPD-117982")
	public void testRemoteStagedDepotEntryJournalArticleUpdatingFriendlyURL()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) ->
				_testStagedDepotEntryJournalArticleUpdatingFriendlyURL(
					_liveDepotEntry.getGroup(), stagingDepotEntry.getGroup()));
	}

	@Test
	@TestInfo("LPD-117982")
	public void testRemoteStagedGroupAssetPublisherWithDepotEntryJournalArticles()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				JournalFolder journalFolder = JournalTestUtil.addFolder(
					stagingDepotEntryGroup.getGroupId(),
					RandomTestUtil.randomString());

				JournalTestUtil.addArticle(
					stagingDepotEntryGroup.getGroupId(),
					journalFolder.getFolderId());

				ServiceContext serviceContext =
					ServiceContextTestUtil.getServiceContext(
						stagingDepotEntryGroup.getGroupId());

				AssetVocabulary assetVocabulary =
					_assetVocabularyLocalService.addVocabulary(
						TestPropsValues.getUserId(),
						stagingDepotEntryGroup.getGroupId(),
						RandomTestUtil.randomString(), serviceContext);

				AssetCategory assetCategory =
					_assetCategoryLocalService.addCategory(
						TestPropsValues.getUserId(),
						stagingDepotEntryGroup.getGroupId(),
						RandomTestUtil.randomString(),
						assetVocabulary.getVocabularyId(), serviceContext);

				serviceContext.setAssetCategoryIds(
					new long[] {assetCategory.getCategoryId()});

				JournalArticle journalArticle = JournalTestUtil.addArticle(
					stagingDepotEntryGroup.getGroupId(),
					JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					serviceContext);

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				String[] assetEntryXmls = {
					_getAssetEntryXml(
						JournalFolder.class.getName(), journalFolder.getUuid()),
					_getAssetEntryXml(
						JournalArticle.class.getName(),
						journalArticle.getArticleResourceUuid())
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

				JournalFolder liveJournalFolder =
					_journalFolderLocalService.
						fetchJournalFolderByUuidAndGroupId(
							journalFolder.getUuid(),
							liveDepotEntryGroup.getGroupId());

				Assert.assertEquals(
					1,
					_journalArticleLocalService.getArticlesCount(
						liveDepotEntryGroup.getGroupId(),
						liveJournalFolder.getFolderId()));

				JournalArticle liveJournalArticle =
					_journalArticleLocalService.fetchLatestArticle(
						liveDepotEntryGroup.getGroupId(),
						journalArticle.getArticleId(),
						WorkflowConstants.STATUS_APPROVED);

				List<AssetCategory> liveAssetCategories =
					_assetCategoryLocalService.getCategories(
						JournalArticle.class.getName(),
						liveJournalArticle.getResourcePrimKey());

				Assert.assertEquals(
					liveAssetCategories.toString(), 1,
					liveAssetCategories.size());

				AssetCategory liveAssetCategory = liveAssetCategories.get(0);

				Assert.assertEquals(
					liveDepotEntryGroup.getGroupId(),
					liveAssetCategory.getGroupId());
				Assert.assertEquals(
					assetCategory.getName(), liveAssetCategory.getName());

				Layout liveLayout =
					_layoutLocalService.getLayoutByUuidAndGroupId(
						layout.getUuid(), _liveGroup.getGroupId(), false);

				PortletPreferences livePortletPreferences =
					_portletPreferencesLocalService.fetchPreferences(
						_portletPreferencesFactory.getPortletPreferencesIds(
							liveLayout.getCompanyId(), liveLayout.getGroupId(),
							0, liveLayout.getPlid(), portletId));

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
							journalFolder.getUuid(),
							journalArticle.getArticleResourceUuid()
						}) {

					Assert.assertNotNull(
						_assetEntryLocalService.fetchEntry(
							liveDepotEntryGroup.getGroupId(), classUuid));
				}
			});
	}

	@Test
	@TestInfo("LPD-117982")
	public void testRemoteStagedGroupJournalArticleWithDepotEntryDDMStructure()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) ->
				_testStagedGroupJournalArticleWithDepotEntryDDMStructure(
					_liveDepotEntry.getGroup(), _liveGroup,
					stagingDepotEntry.getGroup(), stagingGroup));
	}

	@Test
	@TestInfo("LPD-117982")
	public void testRemoteStagedGroupJournalArticleWithDepotEntryFileEntry()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				ServiceContext serviceContext =
					ServiceContextTestUtil.getServiceContext(
						stagingDepotEntryGroup.getGroupId());

				FileEntry fileEntry = _dlAppLocalService.addFileEntry(
					null, TestPropsValues.getUserId(),
					stagingDepotEntryGroup.getGroupId(),
					DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					StringUtil.randomString(), ContentTypes.TEXT_PLAIN,
					StringUtil.randomString(), StringPool.BLANK,
					StringUtil.randomString(), StringUtil.randomString(),
					RandomTestUtil.randomBytes(), null, null, null,
					serviceContext);

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				FriendlyURLEntry friendlyURLEntry =
					_friendlyURLEntryLocalService.getMainFriendlyURLEntry(
						_portal.getClassNameId(FileEntry.class),
						fileEntry.getFileEntryId());

				String urlTitle = friendlyURLEntry.getUrlTitle();

				String stagingFileEntryURL = _getFileEntryURL(
					stagingDepotEntryGroup, urlTitle);

				JournalArticle journalArticle = JournalTestUtil.addArticle(
					stagingGroup.getGroupId(),
					JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					RandomTestUtil.randomString(),
					"<img src=\"" + stagingFileEntryURL + "\" />");

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				String liveContent = StringUtil.replace(
					journalArticle.getContent(), stagingFileEntryURL,
					_getFileEntryURL(liveDepotEntryGroup, urlTitle));

				Assert.assertNotEquals(
					journalArticle.getContent(), liveContent);

				JournalArticle liveJournalArticle =
					_journalArticleLocalService.fetchLatestArticle(
						_liveGroup.getGroupId(), journalArticle.getArticleId(),
						WorkflowConstants.STATUS_APPROVED);

				Assert.assertEquals(
					liveContent, liveJournalArticle.getContent());

				String title = StringUtil.randomString();

				_dlAppLocalService.updateFileEntry(
					TestPropsValues.getUserId(), fileEntry.getFileEntryId(),
					StringUtil.randomString(), ContentTypes.TEXT_PLAIN, title,
					urlTitle, StringPool.BLANK, StringPool.BLANK,
					DLVersionNumberIncrease.MINOR, RandomTestUtil.randomBytes(),
					null, null, null, serviceContext);

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);
				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				liveJournalArticle =
					_journalArticleLocalService.fetchLatestArticle(
						_liveGroup.getGroupId(), journalArticle.getArticleId(),
						WorkflowConstants.STATUS_APPROVED);

				Assert.assertEquals(
					liveContent, liveJournalArticle.getContent());

				FileEntry liveFileEntry =
					_dlAppLocalService.getFileEntryByUuidAndGroupId(
						fileEntry.getUuid(), liveDepotEntryGroup.getGroupId());

				Assert.assertEquals(title, liveFileEntry.getTitle());

				FriendlyURLEntry liveFriendlyURLEntry =
					_friendlyURLEntryLocalService.fetchFriendlyURLEntry(
						liveDepotEntryGroup.getGroupId(),
						_portal.getClassNameId(FileEntry.class), urlTitle);

				Assert.assertEquals(
					liveFileEntry.getFileEntryId(),
					liveFriendlyURLEntry.getClassPK());
			});
	}

	@Test
	@TestInfo({"LPD-XXX", "LPS-154443"})
	public void testRemoteStagedGroupJournalArticleWithDepotEntryFileEntryUpdatingFriendlyURL()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				FileEntry fileEntry = _addFileEntry(
					stagingDepotEntryGroup.getGroupId());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				FriendlyURLEntry friendlyURLEntry =
					_friendlyURLEntryLocalService.getMainFriendlyURLEntry(
						_portal.getClassNameId(FileEntry.class),
						fileEntry.getFileEntryId());

				JournalArticle journalArticle = JournalTestUtil.addArticle(
					stagingGroup.getGroupId(),
					JournalFolderConstants.DEFAULT_PARENT_FOLDER_ID,
					RandomTestUtil.randomString(),
					StringBundler.concat(
						"<img src=\"",
						_getFileEntryURL(
							stagingDepotEntryGroup,
							friendlyURLEntry.getUrlTitle()),
						"\" />"));

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				String urlTitle = StringUtil.toLowerCase(
					RandomTestUtil.randomString());

				_dlAppLocalService.updateFileEntry(
					TestPropsValues.getUserId(), fileEntry.getFileEntryId(),
					fileEntry.getFileName(), fileEntry.getMimeType(),
					fileEntry.getTitle(), urlTitle, fileEntry.getDescription(),
					StringPool.BLANK, DLVersionNumberIncrease.MINOR,
					(byte[])null, null, null, null,
					ServiceContextTestUtil.getServiceContext(
						stagingDepotEntryGroup.getGroupId()));

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);
				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				FileEntry liveFileEntry =
					_dlAppLocalService.getFileEntryByUuidAndGroupId(
						fileEntry.getUuid(), liveDepotEntryGroup.getGroupId());

				for (String liveURLTitle :
						new String[] {
							friendlyURLEntry.getUrlTitle(), urlTitle
						}) {

					FriendlyURLEntry liveFriendlyURLEntry =
						_friendlyURLEntryLocalService.fetchFriendlyURLEntry(
							liveDepotEntryGroup.getGroupId(),
							_portal.getClassNameId(FileEntry.class),
							liveURLTitle);

					Assert.assertEquals(
						liveFileEntry.getFileEntryId(),
						liveFriendlyURLEntry.getClassPK());
				}

				JournalArticle liveJournalArticle =
					_journalArticleLocalService.fetchLatestArticle(
						_liveGroup.getGroupId(), journalArticle.getArticleId(),
						WorkflowConstants.STATUS_APPROVED);

				String liveContent = liveJournalArticle.getContent();

				Assert.assertTrue(
					liveContent,
					liveContent.contains(
						_getFileEntryURL(liveDepotEntryGroup, urlTitle)));
			});
	}

	@Test
	@TestInfo("LPD-XXX")
	public void testRemoteStagedGroupJournalArticleWithDepotEntryImageField()
		throws Exception {

		DepotTestUtil.withRemoteStagingEnabled(
			_liveDepotEntry, _liveGroup,
			(stagingDepotEntry, stagingGroup) -> {
				Group liveDepotEntryGroup = _liveDepotEntry.getGroup();

				Group stagingDepotEntryGroup = stagingDepotEntry.getGroup();

				FileEntry fileEntry = _addFileEntry(
					stagingDepotEntryGroup.getGroupId());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				DDMForm ddmForm = DDMFormTestUtil.createDDMForm();

				ddmForm.addDDMFormField(
					DDMFormTestUtil.createDDMFormField(
						"image", "image", DDMFormFieldTypeConstants.IMAGE,
						"image", false, false, false));

				DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
					stagingGroup.getGroupId(), JournalArticle.class.getName(),
					ddmForm);

				DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
					stagingGroup.getGroupId(), ddmStructure.getStructureId(),
					_portal.getClassNameId(JournalArticle.class));

				JournalArticle journalArticle =
					JournalTestUtil.addArticleWithXMLContent(
						stagingGroup.getGroupId(),
						_getImageFieldContent(fileEntry),
						ddmStructure.getStructureKey(),
						ddmTemplate.getTemplateKey());

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				_assertLiveImageField(
					fileEntry, journalArticle, liveDepotEntryGroup);

				fileEntry = _addFileEntry(stagingDepotEntryGroup.getGroupId());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);

				journalArticle = JournalTestUtil.updateArticle(
					journalArticle, journalArticle.getTitle(),
					_getImageFieldContent(fileEntry));

				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				_assertLiveImageField(
					fileEntry, journalArticle, liveDepotEntryGroup);

				_dlAppLocalService.deleteFileEntry(fileEntry.getFileEntryId());

				DepotStagingTestUtil.publishLayouts(
					stagingDepotEntryGroup, liveDepotEntryGroup);
				DepotStagingTestUtil.publishLayouts(stagingGroup, _liveGroup);

				Assert.assertNull(
					_dlAppLocalService.fetchFileEntryByUuidAndGroupId(
						fileEntry.getUuid(), liveDepotEntryGroup.getGroupId()));
			});
	}

	@Test
	@TestInfo("LPD-117655")
	public void testStagedDepotEntryJournalArticleUpdatingFriendlyURL()
		throws Exception {

		DepotTestUtil.withLocalStagingEnabled(
			_liveDepotEntry,
			stagingDepotEntry ->
				_testStagedDepotEntryJournalArticleUpdatingFriendlyURL(
					_liveDepotEntry.getGroup(), stagingDepotEntry.getGroup()));
	}

	@Test
	@TestInfo("LPD-117655")
	public void testStagedGroupJournalArticleWithDepotEntryDDMStructure()
		throws Exception {

		DepotTestUtil.withLocalStagingEnabled(
			_liveDepotEntry,
			stagingDepotEntry -> DepotTestUtil.withLocalStagingEnabled(
				_liveGroup,
				stagingGroup -> {
					_depotEntryGroupRelLocalService.addDepotEntryGroupRel(
						true, stagingDepotEntry.getDepotEntryId(),
						stagingGroup.getGroupId(), true);

					_testStagedGroupJournalArticleWithDepotEntryDDMStructure(
						_liveDepotEntry.getGroup(), _liveGroup,
						stagingDepotEntry.getGroup(), stagingGroup);
				}));
	}

	private DepotEntry _addDepotEntry() throws Exception {
		return _depotEntryLocalService.addDepotEntry(
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			Collections.emptyMap(), DepotConstants.TYPE_ASSET_LIBRARY,
			ServiceContextTestUtil.getServiceContext());
	}

	private FileEntry _addFileEntry(long groupId) throws Exception {
		return _dlAppLocalService.addFileEntry(
			null, TestPropsValues.getUserId(), groupId,
			DLFolderConstants.DEFAULT_PARENT_FOLDER_ID,
			StringUtil.randomString(), ContentTypes.TEXT_PLAIN,
			StringUtil.randomString(), StringPool.BLANK,
			StringUtil.randomString(), StringPool.BLANK,
			RandomTestUtil.randomBytes(), null, null, null,
			ServiceContextTestUtil.getServiceContext(groupId));
	}

	private void _assertLiveImageField(
			FileEntry fileEntry, JournalArticle journalArticle,
			Group liveDepotEntryGroup)
		throws Exception {

		JournalArticle liveJournalArticle =
			_journalArticleLocalService.fetchLatestArticle(
				_liveGroup.getGroupId(), journalArticle.getArticleId(),
				WorkflowConstants.STATUS_APPROVED);

		DDMFormValues ddmFormValues = liveJournalArticle.getDDMFormValues();

		Map<String, List<DDMFormFieldValue>> ddmFormFieldValuesMap =
			ddmFormValues.getDDMFormFieldValuesMap(true);

		List<DDMFormFieldValue> ddmFormFieldValues = ddmFormFieldValuesMap.get(
			"image");

		DDMFormFieldValue ddmFormFieldValue = ddmFormFieldValues.get(0);

		Value value = ddmFormFieldValue.getValue();

		JSONObject jsonObject = _jsonFactory.createJSONObject(
			value.getString(LocaleUtil.getSiteDefault()));

		FileEntry liveFileEntry =
			_dlAppLocalService.getFileEntryByUuidAndGroupId(
				fileEntry.getUuid(), liveDepotEntryGroup.getGroupId());

		Assert.assertEquals(
			liveFileEntry.getFileEntryId(), jsonObject.getLong("fileEntryId"));

		Assert.assertEquals(
			liveDepotEntryGroup.getGroupId(), jsonObject.getLong("groupId"));
		Assert.assertEquals(fileEntry.getUuid(), jsonObject.getString("uuid"));
	}

	private String _getAssetEntryXml(String className, String classUuid) {
		return StringBundler.concat(
			"<?xml version=\"1.0\"?><asset-entry><asset-entry-type>", className,
			"</asset-entry-type><asset-entry-uuid>", classUuid,
			"</asset-entry-uuid></asset-entry>");
	}

	private String _getFileEntryURL(Group group, String urlTitle) {
		return StringBundler.concat(
			_portal.getPathContext(), "/documents/d", group.getFriendlyURL(),
			StringPool.SLASH, urlTitle);
	}

	private String _getImageFieldContent(FileEntry fileEntry) {
		String languageId = LocaleUtil.toLanguageId(
			LocaleUtil.getSiteDefault());

		return StringBundler.concat(
			"<?xml version=\"1.0\"?><root available-locales=\"", languageId,
			"\" default-locale=\"", languageId,
			"\"><dynamic-element field-reference=\"image\" ",
			"index-type=\"text\" instance-id=\"",
			RandomTestUtil.randomString(8),
			"\" name=\"image\" type=\"image\"><dynamic-content ",
			"language-id=\"", languageId, "\"><![CDATA[",
			JSONUtil.put(
				"alt", StringPool.BLANK
			).put(
				"fileEntryId", fileEntry.getFileEntryId()
			).put(
				"groupId", fileEntry.getGroupId()
			).put(
				"name", fileEntry.getTitle()
			).put(
				"title", fileEntry.getTitle()
			).put(
				"type", "document"
			).put(
				"uuid", fileEntry.getUuid()
			),
			"]]></dynamic-content></dynamic-element></root>");
	}

	private String _getLiveURLTitle(
			JournalArticle journalArticle, Group liveGroup)
		throws Exception {

		JournalArticle liveJournalArticle =
			_journalArticleLocalService.fetchLatestArticle(
				liveGroup.getGroupId(), journalArticle.getArticleId(),
				WorkflowConstants.STATUS_APPROVED);

		return liveJournalArticle.getUrlTitle(LocaleUtil.getDefault());
	}

	private void _testStagedDepotEntryJournalArticleUpdatingFriendlyURL(
			Group liveGroup, Group stagingGroup)
		throws Exception {

		JournalArticle journalArticle = JournalTestUtil.addArticle(
			stagingGroup.getGroupId(), RandomTestUtil.randomString(),
			RandomTestUtil.randomString());

		DepotStagingTestUtil.publishLayouts(stagingGroup, liveGroup);

		Assert.assertEquals(
			journalArticle.getUrlTitle(LocaleUtil.getDefault()),
			_getLiveURLTitle(journalArticle, liveGroup));

		String urlTitle = StringUtil.toLowerCase(RandomTestUtil.randomString());

		_journalArticleLocalService.updateArticle(
			journalArticle.getUserId(), journalArticle.getGroupId(),
			journalArticle.getFolderId(), journalArticle.getArticleId(),
			journalArticle.getVersion(), journalArticle.getTitleMap(),
			journalArticle.getDescriptionMap(),
			HashMapBuilder.put(
				LocaleUtil.getDefault(), urlTitle
			).build(),
			journalArticle.getContent(), journalArticle.getDDMTemplateKey(),
			journalArticle.getLayoutUuid(), 1, 1, 1965, 0, 0, 0, 0, 0, 0, 0,
			true, 0, 0, 0, 0, 0, true, true, false, 0, 0, null, null, null,
			null,
			ServiceContextTestUtil.getServiceContext(
				journalArticle.getGroupId()));

		DepotStagingTestUtil.publishLayouts(stagingGroup, liveGroup);

		Assert.assertEquals(
			urlTitle, _getLiveURLTitle(journalArticle, liveGroup));
	}

	private void _testStagedGroupJournalArticleWithDepotEntryDDMStructure(
			Group liveDepotEntryGroup, Group liveGroup,
			Group stagingDepotEntryGroup, Group stagingGroup)
		throws Exception {

		DDMStructure ddmStructure = DDMStructureTestUtil.addStructure(
			stagingDepotEntryGroup.getGroupId(),
			JournalArticle.class.getName());

		DDMTemplate ddmTemplate = DDMTemplateTestUtil.addTemplate(
			stagingDepotEntryGroup.getGroupId(), ddmStructure.getStructureId(),
			_portal.getClassNameId(JournalArticle.class));

		DepotStagingTestUtil.publishLayouts(
			stagingDepotEntryGroup, liveDepotEntryGroup);

		JournalArticle journalArticle = _journalArticleLocalService.addArticle(
			null, TestPropsValues.getUserId(), stagingGroup.getGroupId(), 0,
			HashMapBuilder.put(
				LocaleUtil.getDefault(), RandomTestUtil.randomString()
			).build(),
			null, DDMStructureTestUtil.getSampleStructuredContent(),
			ddmStructure.getStructureId(), ddmTemplate.getTemplateKey(),
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId()));

		DepotStagingTestUtil.publishLayouts(stagingGroup, liveGroup);

		JournalArticle liveJournalArticle =
			_journalArticleLocalService.fetchLatestArticle(
				liveGroup.getGroupId(), journalArticle.getArticleId(),
				WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			journalArticle.getTitle(), liveJournalArticle.getTitle());

		DDMStructure liveDDMStructure = liveJournalArticle.getDDMStructure();

		Assert.assertEquals(
			liveDepotEntryGroup.getGroupId(), liveDDMStructure.getGroupId());
		Assert.assertEquals(ddmStructure.getUuid(), liveDDMStructure.getUuid());

		journalArticle = JournalTestUtil.updateArticle(
			journalArticle, RandomTestUtil.randomString());

		DepotStagingTestUtil.publishLayouts(stagingGroup, liveGroup);

		liveJournalArticle = _journalArticleLocalService.fetchLatestArticle(
			liveGroup.getGroupId(), journalArticle.getArticleId(),
			WorkflowConstants.STATUS_APPROVED);

		Assert.assertEquals(
			journalArticle.getTitle(), liveJournalArticle.getTitle());

		_journalArticleLocalService.deleteArticle(
			stagingGroup.getGroupId(), journalArticle.getArticleId(),
			ServiceContextTestUtil.getServiceContext(
				stagingGroup.getGroupId()));

		DepotStagingTestUtil.publishLayouts(stagingGroup, liveGroup);

		Assert.assertNull(
			_journalArticleLocalService.fetchLatestArticle(
				liveGroup.getGroupId(), journalArticle.getArticleId(),
				WorkflowConstants.STATUS_ANY));
	}

	@Inject
	private AssetCategoryLocalService _assetCategoryLocalService;

	@Inject
	private AssetEntryLocalService _assetEntryLocalService;

	@Inject
	private AssetVocabularyLocalService _assetVocabularyLocalService;

	@Inject
	private DepotEntryGroupRelLocalService _depotEntryGroupRelLocalService;

	@Inject
	private DepotEntryLocalService _depotEntryLocalService;

	@Inject
	private DLAppLocalService _dlAppLocalService;

	@Inject
	private FriendlyURLEntryLocalService _friendlyURLEntryLocalService;

	@Inject
	private JournalArticleLocalService _journalArticleLocalService;

	@Inject
	private JournalFolderLocalService _journalFolderLocalService;

	@Inject
	private JSONFactory _jsonFactory;

	@Inject
	private LayoutLocalService _layoutLocalService;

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

}