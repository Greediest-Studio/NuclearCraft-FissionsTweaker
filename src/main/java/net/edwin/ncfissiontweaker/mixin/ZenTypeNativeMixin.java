package net.edwin.ncfissiontweaker.mixin;

import net.edwin.ncfissiontweaker.ScriptedSinkRegistration;
import net.edwin.ncfissiontweaker.zen.IFissionGroup;
import net.edwin.ncfissiontweaker.zen.NCOFissionChecker;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import stanhebben.zenscript.annotations.CompareType;
import stanhebben.zenscript.annotations.OperatorType;
import stanhebben.zenscript.compiler.IEnvironmentGlobal;
import stanhebben.zenscript.compiler.ITypeRegistry;
import stanhebben.zenscript.expression.Expression;
import stanhebben.zenscript.expression.ExpressionArithmeticUnary;
import stanhebben.zenscript.expression.ExpressionInstanceOf;
import stanhebben.zenscript.expression.ExpressionNull;
import stanhebben.zenscript.type.ZenTypeNative;
import stanhebben.zenscript.type.natives.JavaMethod;
import stanhebben.zenscript.type.natives.ZenNativeMember;
import stanhebben.zenscript.util.ZenPosition;

import java.util.Map;

@Mixin(value = ZenTypeNative.class, remap = false)
public abstract class ZenTypeNativeMixin {
    @Shadow
    public abstract Class<?> toJavaClass();

    @Shadow
    public abstract Map<String, ZenNativeMember> getStaticMembers();

    @Inject(method = "complete", at = @At("RETURN"))
    private void ncfissiontweaker$registerSinkOverload(ITypeRegistry types, CallbackInfo callback) {
        if (!toJavaClass().getName().equals("nc.integration.crafttweaker.CTRegistration")) return;

        getStaticMembers().get("registerFissionSink").addMethod(JavaMethod.get(types,
                ScriptedSinkRegistration.class, "register", String.class, int.class, NCOFissionChecker.class, String.class));
    }

    @Inject(method = "compare", at = @At("HEAD"), cancellable = true)
    private void ncfissiontweaker$compareGroupWithNull(ZenPosition position, IEnvironmentGlobal environment,
            Expression left, Expression right, CompareType type, CallbackInfoReturnable<Expression> callback) {
        if (toJavaClass() != IFissionGroup.class || !(right instanceof ExpressionNull)
                || (type != CompareType.EQ && type != CompareType.NE)) return;

        Expression hasGroup = new ExpressionInstanceOf(position, left, left.getType());
        callback.setReturnValue(type == CompareType.NE ? hasGroup
                : new ExpressionArithmeticUnary(position, OperatorType.NOT, hasGroup));
    }
}
