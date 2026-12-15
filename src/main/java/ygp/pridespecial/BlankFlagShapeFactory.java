package ygp.pridespecial;

import com.mojang.serialization.MapCodec;
import io.github.queerbric.pride.shape.PrideFlagShape;
import org.slf4j.LoggerFactory;

import java.lang.classfile.ClassFile;
import java.lang.classfile.CodeBuilder;
import java.lang.classfile.TypeKind;
import java.lang.constant.MethodTypeDesc;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.AccessFlag;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import static java.lang.constant.ConstantDescs.*;

public final class BlankFlagShapeFactory extends BuiltinFlagShapes {
    static void load() {
        // Load class.
    }

    public static PrideFlagShape.Type getShapeType() {
        return SHAPE_TYPE;
    }

    public static PrideFlagShape getInstance() {
        return soleInstance;
    }

    private BlankFlagShapeFactory() {}

    private static final PrideFlagShape soleInstance;
    private static final MapCodec<? extends PrideFlagShape> CODEC = codecFactory();
    public static final String ID = "pridespecial:blank";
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
            var constructorHandle = lookup.findConstructor(
                    lookup.lookupClass(), MethodType.methodType(void.class)
            );
            soleInstance = (PrideFlagShape) constructorHandle.invoke();
        } catch (Throwable e) {
            throw new IllegalStateException("Cannot instantiate BlankFlagShape", e);
        }

        SHAPE_TYPE = type;
    }

    private static MapCodec<? extends PrideFlagShape> codecFactory() {
        return MapCodec.unit(BlankFlagShapeFactory::getInstance);
    }

    private static byte[] genShapeClass() {
        final List<? extends Method> methodsToOverride = Arrays.stream(PrideFlagShape.class.getMethods())     // public
                .filter(m -> notDerivedFromObject(m) && Modifier.isAbstract(m.getModifiers()))  // (non-static) abstract
                .toList();

        final var CD_PrideFlagShape = resolveDesc(PrideFlagShape.class);
        final var CD_this = resolveDesc(BlankFlagShapeFactory.class).nested("Impl");

        return ENGINE.build(CD_this, cb -> {
            cb
                    .withVersion(ClassFile.JAVA_21_VERSION, 0)
                    .withFlags(AccessFlag.SUPER, AccessFlag.SYNTHETIC, AccessFlag.FINAL)
                    .withInterfaceSymbols(CD_PrideFlagShape)
                    .withMethodBody(INIT_NAME, MTD_void, 0, cob -> cob
                            .aload(0)
                            .invokespecial(CD_Object, INIT_NAME, MTD_void)
                            .return_()
                    )
                    // toString(), hashCode(), equals() for a singleton class
                    .withMethodBody("toString", MethodTypeDesc.of(CD_String), ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL, cob -> cob
                            .ldc("BlankFlagShape")
                            .areturn()
                    )
                    .withMethodBody("hashCode", MethodTypeDesc.of(CD_int), ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL, cob -> cob
                            .loadConstant(0x33f444ae)   // "滚木棍母".hashCode()
                            .ireturn()
                    )
                    .withMethodBody("equals", MethodTypeDesc.of(CD_boolean, CD_Object), ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL, cob -> cob
                            .aload(1)
                            .instanceOf(CD_this)
                            .ireturn()
                    );
            addCloneStub(cb);

            final var unexpectedMethods = new ArrayList<String>();
            for (final Method method : methodsToOverride) {
                final String methodName = method.getName();
                final MethodTypeDesc methodType = resolveDesc(method);
                final Consumer<CodeBuilder> buildCode;
                if ("type".equals(methodName) && method.getParameterCount() == 0) {
                    buildCode = cob -> cob.ldc(classData(methodType.returnType())).areturn();
                } else if (isRenderMethod(method)) {
                    // leave blank
                    buildCode = cob -> cob.nop().return_();
                } else {
                    // unexpected method, let's do it fail-safe
                    unexpectedMethods.add(method.toString());
                    buildCode = cob -> cob.nop()
                            .ldc(methodType.returnType())
                            .invokestatic(CD_MethodHandles, "zero", MethodTypeDesc.of(CD_MethodHandle, CD_Class))
                            .invokevirtual(CD_MethodHandle, "invokeExact", MethodTypeDesc.of(methodType.returnType()))
                            .return_(TypeKind.from(methodType.returnType()));
                }
                cb.withMethodBody(methodName, methodType, ClassFile.ACC_PUBLIC | ClassFile.ACC_FINAL, buildCode);
            }
            if (!unexpectedMethods.isEmpty()) {
                LoggerFactory.getLogger(BlankFlagShapeFactory.class).error(
                        "Interface {} has {} unexpected abstract methods. Fail-safe implementations are applied but aren't guaranteed to work: \n- {}",
                        CD_PrideFlagShape.descriptorString(),
                        unexpectedMethods.size(), String.join("\n- ", unexpectedMethods)
                );
            }

            if (isSuperInterfaceSerializable()) {
                final var CD_SimpleSerProxy = resolveDesc(SimpleSerProxy.class);
                cb.withMethodBody("writeReplace", MethodTypeDesc.of(CD_Object), ClassFile.ACC_PRIVATE, cob -> cob
                        .invokestatic(CD_SimpleSerProxy, "ofBlank", MethodTypeDesc.of(CD_SimpleSerProxy))
                        .areturn()
                );
            }
        });

    }

    private static boolean isRenderMethod(Method method) {
        if (method.getReturnType() != void.class) return false;
        final String methodName = method.getName();
        return "render".equals(methodName) || "extractRenderState".equals(methodName);
    }
}
