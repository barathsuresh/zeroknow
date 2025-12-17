import Divider from "@mui/material/Divider";
import { jwtDecode } from "jwt-decode";
import { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import toast from "react-hot-toast";
import { useNavigate } from "react-router-dom";
import api from "../../services/api";
import { useMyContext } from "../../store/ContextApi";
import Buttons from "../../utils/Buttons";
import InputField from "../InputField/InputField";

/**
 * OAUTH2 2FA VERIFICATION - Handles 2FA verification after OAuth2 login
 * 
 * WORKFLOW:
 * 1. User logs in via OAuth2 (Google/GitHub)
 * 2. OAuth2RedirectHandler detects 2FA is enabled
 * 3. Redirects here with temporary JWT token
 * 4. User enters 6-digit 2FA code
 * 5. Code is verified against backend
 * 6. If valid, complete login
 */
const VerifyOAuth2FA = () => {
  const [loading, setLoading] = useState(false);
  const { setToken, setIsAdmin } = useMyContext();
  const navigate = useNavigate();

  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm({
    defaultValues: {
      code: "",
    },
    mode: "onTouched",
  });

  // Get JWT token from session storage
  const jwtToken = sessionStorage.getItem('TEMP_JWT_TOKEN');

  useEffect(() => {
    // Redirect to login if no temporary token found
    if (!jwtToken) {
      toast.error("No authentication token found. Please login again.");
      navigate("/login");
    }
  }, [jwtToken, navigate]);

  /**
   * Handles successful 2FA verification
   * Stores token and user info, then redirects to notes page
   */
  const handleSuccessfulLogin = (token, decodedToken) => {
    const user = {
      username: decodedToken.sub,
      roles: decodedToken.roles ? decodedToken.roles.split(",") : [],
    };

    // Store in localStorage for persistent session
    localStorage.setItem("JWT_TOKEN", token);
    localStorage.setItem("USER", JSON.stringify(user));

    // Clear temporary storage
    sessionStorage.removeItem('TEMP_JWT_TOKEN');
    sessionStorage.removeItem('OAUTH2_LOGIN');

    // Update context state
    setToken(token);
    setIsAdmin(user.roles.includes('ROLE_ADMIN'));

    // Navigate to notes page
    navigate("/notes");
  };

  /**
   * Verify 2FA code from authenticator app
   */
  const onVerify2FaHandler = async (data) => {
    const code = data.code;
    setLoading(true);

    try {
      // Create form data with code and JWT token
      const formData = new URLSearchParams();
      formData.append("code", code);
      formData.append("jwtToken", jwtToken);

      // POST to /auth/public/verify-2fa-login for validation
      await api.post("/auth/public/verify-2fa-login", formData, {
        headers: {
          "Content-Type": "application/x-www-form-urlencoded",
        },
      });

      // 2FA verification successful - complete login
      const decodedToken = jwtDecode(jwtToken);
      toast.success("2FA verified successfully!");
      handleSuccessfulLogin(jwtToken, decodedToken);
    } catch (error) {
      console.error("2FA verification error", error);
      toast.error("Invalid 2FA code. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="min-h-[calc(100vh-74px)] flex justify-center items-center">
      <form
        onSubmit={handleSubmit(onVerify2FaHandler)}
        className="sm:w-[450px] w-[360px] shadow-custom py-8 sm:px-8 px-4"
      >
        <div>
          <h1 className="font-montserrat text-center font-bold text-2xl">
            Verify 2FA
          </h1>
          <p className="text-slate-600 text-center">
            Enter the 6-digit code from your authenticator app to complete OAuth2 login
          </p>

          <Divider className="font-semibold pb-4"></Divider>
        </div>

        <div className="flex flex-col gap-2 mt-4">
          <InputField
            label="Enter Code"
            required
            id="code"
            type="text"
            message="*Code is required"
            placeholder="Enter your 2FA code"
            register={register}
            errors={errors}
          />
        </div>
        <Buttons
          disabled={loading}
          onClickhandler={() => {}}
          className="bg-customRed font-semibold text-white w-full py-2 hover:text-slate-400 transition-colors duration-100 rounded-sm my-3"
          type="text"
        >
          {loading ? <span>Loading...</span> : "Verify 2FA"}
        </Buttons>

        <p className="text-center text-sm text-slate-700 mt-4">
          Don't have access to your authenticator app?{" "}
          <button
            type="button"
            onClick={() => {
              sessionStorage.removeItem('TEMP_JWT_TOKEN');
              sessionStorage.removeItem('OAUTH2_LOGIN');
              navigate("/login");
            }}
            className="font-semibold underline hover:text-black"
          >
            Back to Login
          </button>
        </p>
      </form>
    </div>
  );
};

export default VerifyOAuth2FA;
