package net.donila.friend.client;

import java.util.List;
import net.donila.friend.entity.BoryaEntity;
import net.donila.friend.entity.WalkerEntity;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.HumanoidModel.ArmPose;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.Items;

@Environment(EnvType.CLIENT)
final class BoryaModel extends PlayerModel<WalkerEntity> {
    private static final float РУКА_ВПЕРЁД = -0.8F;

    BoryaModel(ModelPart корень) {
        super(корень, true);
    }

    public void prepareMobModel(WalkerEntity who, float шаг, float размах, float доля) {
        this.rightArmPose = who.isUsingItem() && who.getUseItem().is(Items.BOW) ? ArmPose.BOW_AND_ARROW : ArmPose.EMPTY;
        this.leftArmPose = who.isUsingItem() && who.getUsedItemHand() == InteractionHand.OFF_HAND && who.getUseItem().is(Items.SHIELD)
            ? ArmPose.BLOCK
            : ArmPose.EMPTY;
        super.prepareMobModel(who, шаг, размах, доля);
    }

    public void setupAnim(WalkerEntity who, float шаг, float размах, float время, float голова, float наклон) {
        super.setupAnim(who, шаг, размах, время, голова, наклон);
        if (who.hasPose(Pose.SLEEPING)) {
            for (ModelPart часть : List.of(this.rightArm, this.leftArm, this.rightLeg, this.leftLeg)) {
                часть.xRot = 0.0F;
                часть.yRot = 0.0F;
                часть.zRot = 0.0F;
            }

            this.rightSleeve.copyFrom(this.rightArm);
            this.leftSleeve.copyFrom(this.leftArm);
            this.rightPants.copyFrom(this.rightLeg);
            this.leftPants.copyFrom(this.leftLeg);
        } else {
            boolean показывает = who instanceof BoryaEntity боря && боря.показывает();
            if (показывает
                || who.getOffhandItem().is(ItemTags.FLOWERS)
                || who.getOffhandItem().is(ItemTags.FISHES)
                || who.getOffhandItem().is(ItemTags.SWORDS)
                || who.getOffhandItem().is(ItemTags.AXES)) {
                this.leftArm.xRot = -0.8F;
                this.leftArm.yRot = 0.0F;
                this.leftArm.zRot = 0.0F;
                this.leftSleeve.copyFrom(this.leftArm);
            }
        }
    }
}
