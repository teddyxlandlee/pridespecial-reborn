package ygp.pridespecial;

import com.mojang.serialization.*;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.queerbric.pride.data.PrideData;
import io.github.queerbric.pride.shape.PrideFlagShape;
import io.github.queerbric.pride.shape.VerticalPrideFlagShape;
import it.unimi.dsi.fastutil.ints.IntList;
import org.jetbrains.annotations.Contract;

import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.TypeKind;
import java.lang.constant.MethodTypeDesc;
import java.lang.invoke.*;
import java.lang.reflect.AccessFlag;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import static java.lang.constant.ConstantDescs.*;

public final class SingleColorFlagShapeFactory extends BuiltinFlagShapes {

    static void load() {
        // Load class.
    }

    public static PrideFlagShape.Type getShapeType() {
        return SHAPE_TYPE;
    }

    @Contract("_->new")
    public static PrideFlagShape newFlag(int color) {
        return createFlagInternal(color);
    }

    private SingleColorFlagShapeFactory() {}

    private static final MethodHandle scFlagConstructor;
    private static final MapCodec<? extends PrideFlagShape> CODEC = codecFactory();
    public static final String ID = "pridespecial:single";
    private static final PrideFlagShape.Type SHAPE_TYPE;

    static {
        PrideFlagShape.Type type;
        var lookup = MethodHandles.lookup();
        try {
            MethodHandle handleRegister = lookup.findStatic(PrideFlagShape.Type.class, "register", MethodType.methodType(
                    PrideFlagShape.Type.class,
                    Platform.classOfIdentifier(),
                    MapCodec.class
            ));
            type = (PrideFlagShape.Type) handleRegister.invoke(
                    Objects.requireNonNull(Platform.tryParseIdentifier(ID), "Invalid identifier: " + ID),
                    CODEC
            );
        } catch (Throwable t) {
            throw new ExceptionInInitializerError(t);
        }

        try {
            lookup = lookup.defineHiddenClassWithClassData(
                    genShapeClass(), type, true,
                    MethodHandles.Lookup.ClassOption.STRONG
            );
            scFlagConstructor = lookup.findConstructor(
                    lookup.lookupClass(), MethodType.methodType(void.class, int.class)
            ).asType(MethodType.methodType(AbstractSingleColorFlagShape.class, int.class));
        } catch (IllegalAccessException | NoSuchMethodException e) {
            throw new IllegalStateException("Cannot define class", e);
        }

        SHAPE_TYPE = type;
    }

    private static AbstractSingleColorFlagShape createFlagInternal(int color) {
        try {
            return (AbstractSingleColorFlagShape) scFlagConstructor.invokeExact(color);
        } catch (Throwable e) {
            throw new IllegalStateException("Cannot instantiate SingleColorFlagShape", e);
        }
    }

    private static MapCodec<? extends AbstractSingleColorFlagShape> codecFactory() {
        return RecordCodecBuilder.mapCodec(instance -> instance.group(
                PrideData.COLOR_CODEC.fieldOf("color").forGetter(shape -> shape.color)
        ).apply(instance, SingleColorFlagShapeFactory::createFlagInternal));
    }

    private static byte[] genShapeClass() {
        // Why accept default methods: they are anyway delegated
        final List<Method> methodsToOverride = Arrays.stream(PrideFlagShape.class.getMethods())               // public
                .filter(m -> notDerivedFromObject(m) && !Modifier.isStatic(m.getModifiers()))   // (non-static) default|abstract
                .toList();

        final var CD_super = resolveDesc(AbstractSingleColorFlagShape.class);
        final var CD_PrideFlagShape = resolveDesc(PrideFlagShape.class);
        final var CD_this = CD_super.nested("Impl");

        return ENGINE.build(CD_this, cb -> {
            cb
                    .withVersion(ClassFile.JAVA_21_VERSION, 0)
                    .withFlags(AccessFlag.SUPER, AccessFlag.SYNTHETIC, AccessFlag.FINAL)
                    .withInterfaceSymbols(CD_PrideFlagShape)
                    .withSuperclass(CD_super)
                    .withMethodBody(INIT_NAME, MethodTypeDesc.of(CD_void, CD_int), 0, cob -> cob
                            .aload(0)
                            .iload(1)
                            .invokespecial(CD_super, INIT_NAME, MethodTypeDesc.of(CD_void, CD_int))
                            .return_()
                    );
            addCloneStub(cb);

            for (final Method method : methodsToOverride) {
                final String methodName = method.getName();
                final MethodTypeDesc methodType = resolveDesc(method);
                final Consumer<CodeBuilder> buildCode;
                if ("type".equals(methodName) && method.getParameterCount() == 0) {
                    // interface method: `Type type()`;
                    buildCode = cob -> cob.ldc(classData(methodType.returnType())).areturn();
                } else {
                    // delegate to "fake this" (field `wrapped`)
                    buildCode = cob -> {
                        cob.aload(0).getfield(CD_super, "wrapped", CD_PrideFlagShape);
                        for (int i = 0; i < methodType.parameterCount(); i++) {
                            final TypeKind tk = TypeKind.from(methodType.parameterType(i));
                            cob.loadLocal(tk, cob.parameterSlot(i));
                        }
                        cob.invokeinterface(CD_PrideFlagShape, methodName, methodType)
                                .return_(TypeKind.from(methodType.returnType()));
                    };
                }
                cb.withMethodBody(methodName, methodType, ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL, buildCode);
            }

            if (isSuperInterfaceSerializable()) {
                final var CD_SimpleSerProxy = resolveDesc(SimpleSerProxy.class);
                cb.withMethodBody("writeReplace", MethodTypeDesc.of(CD_Object), ClassFile.ACC_PRIVATE, cob -> cob
                        .aload(0)
                        .invokestatic(CD_SimpleSerProxy, "ofSingle", MethodTypeDesc.of(CD_SimpleSerProxy, CD_Object))
                        .areturn()
                );
            }
        });
    }

    private static abstract class AbstractSingleColorFlagShape implements PrideFlagShape {
        protected final int color;
        protected final transient PrideFlagShape wrapped;

        AbstractSingleColorFlagShape(int color) {
            this.color = color;
            this.wrapped = new VerticalPrideFlagShape(IntList.of(color));
        }

        @Override
        public String toString() {
            return "SingleColorFlagShape[color=" + color + ']';
        }

        @Override
        public boolean equals(Object obj) {
            return obj instanceof AbstractSingleColorFlagShape other && this.color == other.color;
        }

        @Override
        public int hashCode() {
            return color ^ 0x7d3120ba;  // hashCode of romaji `isshoku / 一色`
        }
    }

    static int serialGetColor(Object obj) {
        return ((AbstractSingleColorFlagShape) obj).color;
    }
}
