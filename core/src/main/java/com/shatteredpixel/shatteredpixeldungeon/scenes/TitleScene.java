/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.effects.Fireball;
import com.shatteredpixel.shatteredpixeldungeon.messages.Languages;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.services.news.News;
import com.shatteredpixel.shatteredpixeldungeon.services.updates.Updates;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DiligentSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ScorpioSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ShieldBreakerSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SoldierSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TenguSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.Archs;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSeedMenuV2;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndSettings;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Gizmo;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Callback;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.PointF;

public class TitleScene extends PixelScene {

	private Image title;
	private Image signs;

	private StyledButton btnPlay;
	private StyledButton btnSupport;
	private StyledButton btnChanges;
	private StyledButton btnSettings;
	private StyledButton btnAbout;
	private StyledButton btnSeedMenu;

	private boolean inPortalEvent = false;

	@Override
	public void create() {
		super.create();

		Music.INSTANCE.playTracks(
				new String[]{Assets.Tracks.THEME_1, Assets.Tracks.THEME_2},
				new float[]{1, 1},
				false
		);

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;

		Archs archs = new Archs();
		archs.setSize(w, h);
		add(archs);

		Image bg = new Image(Assets.Interfaces.TITLE_BG);
		bg.scale.set(Math.max(w / bg.width(), h / bg.height()));
		bg.x = (w - bg.width()) / 2f;
		bg.y = (h - bg.height()) / 2f;
		add(bg);

		title = BannerSprites.get(BannerSprites.Type.PIXEL_DUNGEON);
		add(title);

		float topRegion = Math.max(title.height - 6, h * 0.45f);

		title.x = (w - title.width()) / 2f;
		title.y = (topRegion - title.height()) / 2f;

		align(title);

		signs = new Image(BannerSprites.get(BannerSprites.Type.PIXEL_DUNGEON_SIGNS));
		signs.copy(title);
		add(signs);

		final Chrome.Type GREY_TR = Chrome.Type.GREY_BUTTON_TR;

		btnPlay = new StyledButton(GREY_TR, Messages.get(this, "enter")) {
			@Override
			protected void onClick() {
				if (GamesInProgress.checkAll().size() == 0) {
					GamesInProgress.selectedClass = null;
					GamesInProgress.curSlot = 1;
					ShatteredPixelDungeon.switchScene(HeroSelectScene.class);
				} else {
					ShatteredPixelDungeon.switchNoFade(StartScene.class);
				}
			}

			@Override
			protected boolean onLongClick() {
				return true;
			}
		};
		btnPlay.icon(Icons.get(Icons.ENTER));
		add(btnPlay);

		btnSupport = new StyledButton(GREY_TR, Messages.get(this, "support")) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(SupporterScene.class);
			}
		};
		btnSupport.icon(Icons.get(Icons.GOLD));
		add(btnSupport);

		btnChanges = new StyledButton(GREY_TR, Messages.get(this, "changes")) {
			@Override
			protected void onClick() {
				Updates.clearInstallNotice();
				ShatteredPixelDungeon.switchNoFade(ChangesScene.class);
			}
		};
		btnChanges.icon(Icons.get(Icons.CHANGES));
		add(btnChanges);

		btnSettings = new StyledButton(GREY_TR, Messages.get(this, "settings")) {
			@Override
			protected void onClick() {
				add(new WndSettings());
			}
		};
		btnSettings.icon(Icons.get(Icons.PREFS));
		add(btnSettings);

		btnAbout = new StyledButton(GREY_TR, Messages.get(this, "about")) {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade(RankingsScene.class);
			}
		};
		btnAbout.icon(Icons.get(Icons.BADGES));
		add(btnAbout);

		btnSeedMenu = new StyledButton(GREY_TR, "Сиды") {
			@Override
			protected void onClick() {
				add(new WndSeedMenuV2());
			}
		};
		btnSeedMenu.icon(Icons.get(Icons.MAGNIFIER));
		add(btnSeedMenu);

		final int BTN_HEIGHT = 20;
		int GAP = 2;

		layoutButtons(w, h, BTN_HEIGHT, GAP);

		if (SPDSettings.updates()) {
			Updates.checkForUpdates(false, new Updates.UpdateCallback() {
				@Override
				public void onUpdateChecked() {
					// no-op
				}
			});
		}

		if (SPDSettings.news()) {
			News.checkForNews();
		}

		ExitButton btnExit = new ExitButton();
		btnExit.setPos(w - btnExit.width(), 0);
		add(btnExit);

		fadeIn();
	}

	private void layoutButtons(int w, int h, int btnHeight, int gap) {
		float buttonAreaTop = h - btnHeight * 3 - gap * 4;
		if (landscape()) {
			float btnWidth = Math.min(200, (w - 40) / 2f);
			float leftX = w / 2f - btnWidth - gap / 2f;
			float rightX = w / 2f + gap / 2f;

			btnPlay.setRect(leftX, buttonAreaTop, btnWidth * 2 + gap, btnHeight);
			btnSupport.setRect(leftX, buttonAreaTop + btnHeight + gap, btnWidth, btnHeight);
			btnChanges.setRect(rightX, buttonAreaTop + btnHeight + gap, btnWidth, btnHeight);
			btnSettings.setRect(leftX, buttonAreaTop + (btnHeight + gap) * 2, btnWidth * 0.65f, btnHeight);
			btnSeedMenu.setRect(leftX + btnWidth * 0.65f + gap, buttonAreaTop + (btnHeight + gap) * 2, btnWidth * 0.7f - gap, btnHeight);
			btnAbout.setRect(rightX + btnWidth * 0.35f + gap, buttonAreaTop + (btnHeight + gap) * 2, btnWidth * 0.65f - gap, btnHeight);
		} else {
			float btnWidth = Math.min(140, w - 24);
			float x = (w - btnWidth) / 2f;

			btnPlay.setRect(x, buttonAreaTop - btnHeight - gap, btnWidth, btnHeight);
			btnSupport.setRect(x, buttonAreaTop, btnWidth, btnHeight);
			btnChanges.setRect(x, buttonAreaTop + btnHeight + gap, btnWidth, btnHeight);
			btnSettings.setRect(x, buttonAreaTop + (btnHeight + gap) * 2, btnWidth / 2f - gap / 2f, btnHeight);
			btnSeedMenu.setRect(x + btnWidth / 2f + gap / 2f, buttonAreaTop + (btnHeight + gap) * 2, btnWidth / 2f - gap / 2f, btnHeight);
			btnAbout.setRect(x, buttonAreaTop + (btnHeight + gap) * 3, btnWidth, btnHeight);
		}

		align(btnPlay);
		align(btnSupport);
		align(btnChanges);
		align(btnSettings);
		align(btnSeedMenu);
		align(btnAbout);
	}

	@Override
	protected void onBackPressed() {
		if (!inPortalEvent) {
			super.onBackPressed();
		}
	}
}
