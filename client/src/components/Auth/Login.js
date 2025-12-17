import Divider from "@mui/material/Divider";
import { jwtDecode } from "jwt-decode";
import React, { useEffect, useState } from "react";
import { useForm } from "react-hook-form";
import toast from "react-hot-toast";
import { FaGithub } from "react-icons/fa";
import { FcGoogle } from "react-icons/fc";
import { Link, useNavigate } from "react-router-dom";
import api from "../../services/api";
import { useMyContext } from "../../store/ContextApi";
import Buttons from "../../utils/Buttons";
import InputField from "../InputField/InputField";

const apiUrl = process.env.REACT_APP_API_URL;

const Login = () => {
  // TWO-STEP LOGIN PROCESS:
  // Step 1: Username/password authentication
  // Step 2: 2FA code verification (if enabled)
  const [step, setStep] = useState(1);
  
  // JWT token received after step 1 (contains is2faEnabled claim)
  const [jwtToken, setJwtToken] = useState("");
  
  const [loading, setLoading] = useState(false);
  
  // Access the token and setToken function using the useMyContext hook from the ContextProvider
  const { setToken, token } = useMyContext();
  const navigate = useNavigate();

  //react hook form initialization
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm({
    defaultValues: {
      username: "",
      password: "",
      code: "",
    },
    mode: "onTouched",
  });

  /**
   * Handles successful login after authentication (and 2FA if enabled)
   * Stores JWT token and user info in localStorage and context
   */
  const handleSuccessfulLogin = (token, decodedToken) => {
    // Extract user info from JWT token claims
    const user = {
      username: decodedToken.sub,
      roles: decodedToken.roles ? decodedToken.roles.split(",") : [],
    };
    
    // Store token and user info in localStorage
    localStorage.setItem("JWT_TOKEN", token);
    localStorage.setItem("USER", JSON.stringify(user));

    // Store token in context state for app-wide access
    setToken(token);

    // Navigate to notes page after successful login
    navigate("/notes");
  };

  /**
   * STEP 1: Handle username/password login
   * 
   * WORKFLOW:
   * 1. Send credentials to backend
   * 2. Receive JWT token
   * 3. Decode token to check is2faEnabled claim
   * 4a. If 2FA enabled: Move to step 2 (show 2FA input)
   * 4b. If 2FA disabled: Complete login immediately
   */
  const onLoginHandler = async (data) => {
    try {
      setLoading(true);
      // POST to /auth/public/signin with username and password
      const response = await api.post("/auth/public/signin", data);

      // Show success message
      toast.success("Login Successful");

      // Reset form fields
      reset();

      if (response.status === 200 && response.data.jwtToken) {
        // Save JWT token temporarily
        setJwtToken(response.data.jwtToken);
        
        // Decode token to check if 2FA is enabled
        const decodedToken = jwtDecode(response.data.jwtToken);
        
        // Debug: Log 2FA status from token
        console.log("2FA Status from token:", decodedToken.is2faEnabled);
        
        if (decodedToken.is2faEnabled) {
          // 2FA is enabled - show 2FA verification form
          console.log("2FA is enabled - showing verification form");
          setStep(2);
        } else {
          // 2FA is disabled - complete login directly
          console.log("2FA is disabled - completing login");
          handleSuccessfulLogin(response.data.jwtToken, decodedToken);
        }
      } else {
        toast.error(
          "Login failed. Please check your credentials and try again."
        );
      }
    } catch (error) {
      if (error) {
        toast.error("Invalid credentials");
      }
    } finally {
      setLoading(false);
    }
  };

  /**
   * STEP 2: Verify 2FA code from authenticator app
   * 
   * WORKFLOW:
   * 1. User enters 6-digit code from Google Authenticator/Authy
   * 2. Send code + JWT token to backend for verification
   * 3. Backend validates code against user's secret key
   * 4. If valid, complete login and store token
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
      handleSuccessfulLogin(jwtToken, decodedToken);
    } catch (error) {
      console.error("2FA verification error", error);
      toast.error("Invalid 2FA code. Please try again.");
    } finally {
      setLoading(false);
    }
  };

  // Redirect to home if user is already logged in
  useEffect(() => {
    if (token) navigate("/");
  }, [navigate, token]);

  // TWO-STEP FORM RENDERING:
  // Step 1: Login form (username/password)
  // Step 2: 2FA verification form (6-digit code)
  return (
    <div className="min-h-[calc(100vh-74px)] flex justify-center items-center">
      {step === 1 ? (
        <React.Fragment>
          <form
            onSubmit={handleSubmit(onLoginHandler)}
            className="sm:w-[450px] w-[360px]  shadow-custom py-8 sm:px-8 px-4"
          >
            <div>
              <h1 className="font-montserrat text-center font-bold text-2xl">
                Login Here
              </h1>
              <p className="text-slate-600 text-center">
                Please Enter your username and password{" "}
              </p>
              <div className="flex items-center justify-between gap-1 py-5 ">
                <Link
                  to={`${apiUrl}/oauth2/authorization/google`}
                  className="flex gap-1 items-center justify-center flex-1 border p-2 shadow-sm shadow-slate-200 rounded-md hover:bg-slate-300 transition-all duration-300"
                >
                  <span>
                    <FcGoogle className="text-2xl" />
                  </span>
                  <span className="font-semibold sm:text-customText text-xs">
                    Login with Google
                  </span>
                </Link>
                <Link
                  to={`${apiUrl}/oauth2/authorization/github`}
                  className="flex gap-1 items-center justify-center flex-1 border p-2 shadow-sm shadow-slate-200 rounded-md hover:bg-slate-300 transition-all duration-300"
                >
                  <span>
                    <FaGithub className="text-2xl" />
                  </span>
                  <span className="font-semibold sm:text-customText text-xs">
                    Login with Github
                  </span>
                </Link>
              </div>

              <Divider className="font-semibold">OR</Divider>
            </div>

            <div className="flex flex-col gap-2">
              <InputField
                label="UserName"
                required
                id="username"
                type="text"
                message="*UserName is required"
                placeholder="type your username"
                register={register}
                errors={errors}
              />{" "}
              <InputField
                label="Password"
                required
                id="password"
                type="password"
                message="*Password is required"
                placeholder="type your password"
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
              {loading ? <span>Loading...</span> : "LogIn"}
            </Buttons>
            <p className=" text-sm text-slate-700 ">
              <Link
                className=" underline hover:text-black"
                to="/forgot-password"
              >
                Forgot Password?
              </Link>
            </p>

            <p className="text-center text-sm text-slate-700 mt-6">
              Don't have an account?{" "}
              <Link
                className="font-semibold underline hover:text-black"
                to="/signup"
              >
                SignUp
              </Link>
            </p>
          </form>
        </React.Fragment>
      ) : (
        <React.Fragment>
          <form
            onSubmit={handleSubmit(onVerify2FaHandler)}
            className="sm:w-[450px] w-[360px]  shadow-custom py-8 sm:px-8 px-4"
          >
            <div>
              <h1 className="font-montserrat text-center font-bold text-2xl">
                Verify 2FA
              </h1>
              <p className="text-slate-600 text-center">
                Enter the correct code to complete 2FA Authentication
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
          </form>
        </React.Fragment>
      )}
    </div>
  );
};

export default Login;
